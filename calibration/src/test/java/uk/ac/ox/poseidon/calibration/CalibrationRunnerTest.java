/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2026, University of Oxford.
 *
 * University of Oxford means the Chancellor, Masters and Scholars of the
 * University of Oxford, having an administrative office at Wellington
 * Square, Oxford OX1 2JD, UK.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package uk.ac.ox.poseidon.calibration;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD;
import static uk.ac.ox.poseidon.calibration.CalibrationRunner.evaluateSeparately;
import static uk.ac.ox.poseidon.calibration.CalibrationRunner.formatReport;
import static uk.ac.ox.poseidon.core.time.Factories.period;

import com.google.common.collect.ImmutableMap;
import com.google.common.primitives.ImmutableLongArray;
import io.jenetics.AltererResult;
import io.jenetics.DoubleChromosome;
import io.jenetics.DoubleGene;
import io.jenetics.Genotype;
import io.jenetics.Optimize;
import io.jenetics.Phenotype;
import io.jenetics.engine.EvolutionDurations;
import io.jenetics.engine.EvolutionResult;
import io.jenetics.util.ISeq;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import uk.ac.ox.poseidon.calibration.CalibrationProblem.SimulationTimes;
import uk.ac.ox.poseidon.core.Scenario;

class CalibrationRunnerTest {

  @Test
  void optimizationReturnsAnIntegerThatCanBeReappliedToTheScenario() {
    final var scenario = new Scenario(
      LocalDate.of(2020, 1, 1),
      Map.of("period", period(Period.ofDays(1)))
    );
    final var problem = new CalibrationProblem(
      scenario,
      Period.ofDays(1),
      ImmutableMap.of("period.days", new IntegerParameterRange(2, 2)),
      simulation -> simulation.getComponent(Period.class).getDays(),
      ImmutableLongArray.of(1)
    );

    final var result = CalibrationRunner.minimize(
      problem,
      new CalibrationRunner.Options(4, 1, 0, 0)
    );

    assertThat(result.getParameters()).containsEntry("period.days", 2);
    assertThat(problem.fitness().apply(result.getParameters())).isEqualTo(2.0);
  }

  @Test
  void altersThePopulationWithTheGivenAlterer() {
    final var problem = new CalibrationProblem(
      new Scenario(
        LocalDate.of(2020, 1, 1),
        Map.of("period", period(Period.ofDays(1)))
      ),
      Period.ofDays(1),
      ImmutableMap.of("period.days", new IntegerParameterRange(0, 4)),
      simulation -> simulation.getComponent(Period.class).getDays(),
      ImmutableLongArray.of(1)
    );
    final AtomicInteger alterations = new AtomicInteger();

    CalibrationRunner.minimize(
      problem,
      new CalibrationRunner.Options(4, 2, 0, 0, (population, _) -> {
        alterations.incrementAndGet();
        return new AltererResult<>(population.asISeq());
      })
    );

    assertThat(alterations).hasPositiveValue();
  }

  @Test
  void reportsTheShareOfTheProcessorsTheSimulationsUsed() {
    // 6 simulations of 100 s each over 200 s on 4 processors: 600 / (200 × 4)
    assertThat(
      formatReport(
        3,
        1234.5678,
        Duration.ofSeconds(200),
        new SimulationTimes(6, Duration.ofSeconds(600), Duration.ofSeconds(12)),
        4
      )
    ).isEqualTo(
      "generation=3 best_fitness=1234.57 wall_seconds=200.0 simulations=6 " +
        "simulation_seconds=600.0 building_seconds=12.0 processors=4 machine_use=0.75"
    );
  }

  @Test
  void reportsNoUseWhenNoTimePassed() {
    assertThat(
      formatReport(
        1,
        0.0,
        Duration.ZERO,
        new SimulationTimes(0, Duration.ZERO, Duration.ZERO),
        4
      )
    ).endsWith("machine_use=0.00");
  }

  /**
   * Jenetics would run a batch this small in one task, one evaluation after
   * another; each evaluation here waits until another has started, so that
   * would wait in vain.
   */
  @Test
  @Timeout(value = 30, threadMode = SEPARATE_THREAD)
  void evaluatesEachIndividualAtTheSameTimeAsTheOthers() {
    final CyclicBarrier twoRunning = new CyclicBarrier(2);
    final AtomicInteger evaluated = new AtomicInteger();
    final Runnable evaluation = () -> {
      try {
        twoRunning.await(10, SECONDS);
      } catch (
        final InterruptedException
        | BrokenBarrierException
        | TimeoutException e
      ) {
        throw new IllegalStateException(
          "The evaluations did not run at the same time",
          e
        );
      }
      evaluated.incrementAndGet();
    };

    evaluateSeparately(ISeq.of(evaluation, evaluation, evaluation, evaluation));

    assertThat(evaluated).hasValue(4);
  }

  // The other candidates of so wide a range would find the target only by
  // luck, so the best parameters are the starting candidate's
  @Test
  void theSearchStartsFromTheStartingCandidateAndReportsTheBestParameters() {
    final var problem = periodProblem(100_000);
    final SequencedMap<String, Number> startingCandidate =
      new LinkedHashMap<>();
    startingCandidate.put("period.days", 3);

    final List<String> lines = linesPrintedBy(() ->
      CalibrationRunner.minimize(
        problem,
        new CalibrationRunner.Options(4, 2, 0, 0, 0, 1),
        startingCandidate
      )
    );

    assertThat(lines).hasSize(4);
    assertThat(lines.get(0)).startsWith("generation=1 best_fitness=0.00000 ");
    assertThat(lines.get(1)).isEqualTo("best_parameters={period.days=3}");
    assertThat(lines.get(2)).startsWith("generation=2 best_fitness=0.00000 ");
    assertThat(lines.get(3)).isEqualTo("best_parameters={period.days=3}");
  }

  @Test
  void theReportKeepsTheBestParametersOfAnEarlierGeneration() {
    final var reporter = new CalibrationRunner.Reporter(periodProblem(4), 1, 1);

    final List<String> lines = linesPrintedBy(() -> {
      reporter.report(evolutionResult(1, 0.3, 1));
      reporter.report(evolutionResult(2, 0.7, 5));
    });

    assertThat(lines).hasSize(4);
    assertThat(lines.get(2)).startsWith("generation=2 best_fitness=1.00000 ");
    assertThat(lines.get(3)).isEqualTo("best_parameters={period.days=1}");
  }

  private static List<String> linesPrintedBy(final Runnable runnable) {
    final PrintStream standardOutput = System.out;
    final var printedBytes = new ByteArrayOutputStream();
    System.setOut(new PrintStream(printedBytes, true, StandardCharsets.UTF_8));
    try {
      runnable.run();
    } finally {
      System.setOut(standardOutput);
    }
    return printedBytes.toString(StandardCharsets.UTF_8).lines().toList();
  }

  /** The best candidate has a period of three days. */
  private static CalibrationProblem periodProblem(final int maxDays) {
    return new CalibrationProblem(
      new Scenario(
        LocalDate.of(2020, 1, 1),
        Map.of("period", period(Period.ofDays(1)))
      ),
      Period.ofDays(1),
      ImmutableMap.of("period.days", new IntegerParameterRange(0, maxDays)),
      simulation ->
        Math.abs(simulation.getComponent(Period.class).getDays() - 3),
      ImmutableLongArray.of(1)
    );
  }

  private static EvolutionResult<DoubleGene, Double> evolutionResult(
    final long generation,
    final double allele,
    final double fitness
  ) {
    return EvolutionResult.of(
      Optimize.MINIMUM,
      ISeq.of(
        Phenotype.of(
          Genotype.of(DoubleChromosome.of(DoubleGene.of(allele, 0.0, 1.0))),
          generation,
          fitness
        )
      ),
      generation,
      EvolutionDurations.ZERO,
      0,
      0,
      0
    );
  }
}
