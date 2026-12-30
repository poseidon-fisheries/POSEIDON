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
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD;
import static uk.ac.ox.poseidon.core.time.Factories.period;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import com.google.common.collect.ImmutableMap;
import com.google.common.primitives.ImmutableLongArray;
import io.jenetics.DoubleChromosome;
import io.jenetics.DoubleGene;
import io.jenetics.Genotype;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeoutException;
import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import uk.ac.ox.poseidon.calibration.CalibrationProblem.SimulationTimes;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;

/**
 * Runs an empty scenario for a day; the evaluator's score is the simulation's
 * seed.
 */
class CalibrationProblemTest {

  private static CalibrationProblem problem(
    final ToDoubleFunction<Simulation> evaluator,
    final long... seeds
  ) {
    return new CalibrationProblem(
      new Scenario(LocalDate.of(2020, 1, 1), Map.of()),
      Period.ofDays(1),
      ImmutableMap.of(),
      evaluator,
      ImmutableLongArray.copyOf(seeds)
    );
  }

  private static double evaluate(final CalibrationProblem problem) {
    return problem.fitness().apply(new LinkedHashMap<>());
  }

  @Test
  void theFitnessIsTheMeanScoreOverTheSeeds() {
    assertThat(evaluate(problem(Simulation::seed, 1, 2, 6))).isEqualTo(3.0);
  }

  @Test
  void anObjectiveScoresTheValuesOfAllSeedsTogetherInTheirOrder() {
    final List<List<Long>> scoredSeeds = new ArrayList<>();
    final CalibrationProblem problem = new CalibrationProblem(
      new Scenario(LocalDate.of(2020, 1, 1), Map.of()),
      Period.ofDays(1),
      ImmutableMap.of(),
      Simulation::seed,
      seeds -> {
        scoredSeeds.add(seeds);
        return 42.0;
      },
      ImmutableLongArray.of(6, 1, 2)
    );

    assertThat(evaluate(problem)).isEqualTo(42.0);
    assertThat(scoredSeeds).containsExactly(List.of(6L, 1L, 2L));
  }

  /**
   * Each seed waits until the other has started: run one after the other, the
   * first would wait in vain. Two seeds, because the common pool may have a
   * single worker on a small machine, which with the calling thread still runs
   * two at once.
   */
  @Test
  @Timeout(value = 30, threadMode = SEPARATE_THREAD)
  void runsTheSeedsOfAnEvaluationAtTheSameTime() {
    final CyclicBarrier bothRunning = new CyclicBarrier(2);
    final CalibrationProblem problem = problem(
      simulation -> {
        try {
          bothRunning.await(10, SECONDS);
        } catch (
          final InterruptedException
          | BrokenBarrierException
          | TimeoutException e
        ) {
          throw new IllegalStateException(
            "The seeds did not run at the same time",
            e
          );
        }
        return simulation.seed();
      },
      1,
      2
    );

    assertThat(evaluate(problem)).isEqualTo(1.5);
  }

  @Test
  void scoresEachSimulationAfterRunningItForTheWholeDuration() {
    final List<LocalDateTime> scoredAt = new CopyOnWriteArrayList<>();
    final CalibrationProblem problem = problem(
      simulation -> {
        scoredAt.add(simulation.getTemporalSchedule().now());
        return 0;
      },
      1,
      2
    );

    evaluate(problem);

    final LocalDateTime endOfRun = LocalDate.of(2020, 1, 2).atStartOfDay();
    assertThat(scoredAt).containsExactly(endOfRun, endOfRun);
  }

  @Test
  void eachCandidateRunsAScenarioDerivedWithItsValues() {
    final CalibrationProblem problem = new CalibrationProblem(
      new Scenario(LocalDate.of(2020, 1, 1), Map.of("number", object(1.0))),
      Period.ofDays(1),
      ImmutableMap.of("number.value", new LinearParameterRange(0, 10)),
      simulation -> simulation.getComponent(Double.class),
      ImmutableLongArray.of(1)
    );
    final SequencedMap<String, Number> parameters = new LinkedHashMap<>();
    parameters.put("number.value", 2.0);

    assertThat(problem.fitness().apply(parameters)).isEqualTo(2.0);
  }

  @Test
  void codecDecodesMixedRangesInAddressOrderAndKeepsIntegers() {
    final var problem = new CalibrationProblem(
      new Scenario(LocalDate.of(2020, 1, 1), Map.of()),
      Period.ofDays(1),
      ImmutableMap.of(
        "linear",
        new LinearParameterRange(0, 10),
        "logarithmic",
        new LogarithmicParameterRange(0.01, 1),
        "integer",
        new IntegerParameterRange(0, 4)
      ),
      Simulation::seed,
      ImmutableLongArray.of(1)
    );
    final var parameters = problem
      .codec()
      .decode(
        Genotype.of(
          DoubleChromosome.of(
            DoubleGene.of(0.5, 0, 1),
            DoubleGene.of(0.5, 0, 1),
            DoubleGene.of(0.5, 0, 1)
          )
        )
      );

    assertThat(parameters.sequencedKeySet()).containsExactly(
      "linear",
      "logarithmic",
      "integer"
    );
    assertThat(parameters.get("linear")).isEqualTo(5.0);
    assertThat(parameters.get("logarithmic").doubleValue()).isCloseTo(
      0.1,
      within(1e-15)
    );
    assertThat(parameters.get("integer")).isEqualTo(2);
  }

  // Jenetics replaces a candidate that has an invalid gene with a random one
  @Test
  void aCandidateAtTheEndsOfItsRangesIsEncodedAsValidGenes() {
    final var problem = problemWithRanges(
      ImmutableMap.of(
        "a",
        new LinearParameterRange(0, 10),
        "b",
        new LogarithmicParameterRange(0.01, 1),
        "c",
        new IntegerParameterRange(0, 4)
      )
    );
    final SequencedMap<String, Number> candidate = new LinkedHashMap<>();
    candidate.put("c", 4);
    candidate.put("b", 0.01);
    candidate.put("a", 10.0);

    final var genotype = problem.codec().encode(candidate);
    final var decodedCandidate = problem.codec().decode(genotype);

    assertThat(genotype.isValid()).isTrue();
    assertThat(decodedCandidate.get("a").doubleValue()).isCloseTo(
      10,
      within(1e-12)
    );
    assertThat(decodedCandidate).containsEntry("b", 0.01).containsEntry("c", 4);
  }

  // Jenetics takes -0.0 as below 0.0
  @Test
  void aNegativeZeroIsEncodedAsAValidGene() {
    final var problem = problemWithRanges(
      ImmutableMap.of("a", new LinearParameterRange(0, 10))
    );
    final SequencedMap<String, Number> candidate = new LinkedHashMap<>();
    candidate.put("a", -0.0);

    assertThat(problem.codec().encode(candidate).isValid()).isTrue();
  }

  @Test
  void aCandidateMustHaveTheCalibratedAddresses() {
    final var problem = problemWithRanges(
      ImmutableMap.of("a", new LinearParameterRange(0, 10))
    );
    final SequencedMap<String, Number> candidate = new LinkedHashMap<>();

    assertThatIllegalArgumentException().isThrownBy(() ->
      problem.codec().encode(candidate)
    );

    candidate.put("a", 5.0);
    candidate.put("b", 1.0);

    assertThatIllegalArgumentException().isThrownBy(() ->
      problem.codec().encode(candidate)
    );
  }

  @Test
  void aCalibrationWithoutSeedsIsRefused() {
    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        new CalibrationProblem(
          new Scenario(LocalDate.of(2020, 1, 1), Map.of()),
          Period.ofDays(1),
          ImmutableMap.of(),
          Simulation::seed,
          ImmutableLongArray.of()
        )
      )
      .withMessageContaining("seed");
  }

  private static CalibrationProblem problemWithRanges(
    final ImmutableMap<String, ParameterRange> parameterRanges
  ) {
    return new CalibrationProblem(
      new Scenario(LocalDate.of(2020, 1, 1), Map.of()),
      Period.ofDays(1),
      parameterRanges,
      Simulation::seed,
      ImmutableLongArray.of(1)
    );
  }

  @Test
  void decodedIntegerCanBeAppliedToAnIntScenarioField() {
    final var problem = new CalibrationProblem(
      new Scenario(
        LocalDate.of(2020, 1, 1),
        Map.of("number", period(Period.ofDays(1)))
      ),
      Period.ofDays(1),
      ImmutableMap.of("number.days", new IntegerParameterRange(0, 4)),
      simulation -> simulation.getComponent(Period.class).getDays(),
      ImmutableLongArray.of(1)
    );
    final var parameters = problem
      .codec()
      .decode(Genotype.of(DoubleChromosome.of(DoubleGene.of(0.5, 0, 1))));

    assertThat(problem.fitness().apply(parameters)).isEqualTo(2.0);
  }

  @Test
  void countsAndTimesTheSimulationsSinceTheLastCall() {
    final CalibrationProblem problem = problem(Simulation::seed, 1, 2, 3);
    evaluate(problem);
    evaluate(problem);

    final SimulationTimes times = problem.takeSimulationTimes();
    assertThat(times.simulations()).isEqualTo(6);
    assertThat(times.building()).isPositive();
    assertThat(times.total()).isGreaterThan(times.building());

    assertThat(problem.takeSimulationTimes()).isEqualTo(
      new SimulationTimes(0, Duration.ZERO, Duration.ZERO)
    );
  }

  @Test
  void countsASimulationWhoseEvaluationFails() {
    final CalibrationProblem problem = problem(simulation -> {
      throw new IllegalStateException("failed");
    }, 1);
    try {
      evaluate(problem);
    } catch (final IllegalStateException e) {
      // expected
    }

    assertThat(problem.takeSimulationTimes().simulations()).isEqualTo(1);
  }
}
