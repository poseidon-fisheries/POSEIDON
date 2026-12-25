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

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.stream.Collectors.toMap;

import com.google.common.collect.ImmutableMap;
import com.google.common.primitives.ImmutableLongArray;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import io.jenetics.DoubleChromosome;
import io.jenetics.DoubleGene;
import io.jenetics.Genotype;
import io.jenetics.engine.InvertibleCodec;
import io.jenetics.engine.Problem;
import java.time.Duration;
import java.time.temporal.TemporalAmount;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import lombok.Getter;
import lombok.NonNull;
import lombok.Value;
import lombok.experimental.Accessors;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;

/**
 * A jenetics {@link Problem} that calibrates some of a {@link Scenario}'s
 * values by running it forward for a fixed duration, once per seed, and
 * scoring the outcome. A candidate solution is a map of address to value, each
 * value encoded as an allele in {@code [0.0, 1.0]} that {@link #codec()}
 * decodes through that address's {@code parameterRanges} entry;
 * {@link #fitness()} derives a scenario with those values (see
 * {@link Scenario#with}), runs it for every seed in {@code seeds} and scores
 * the runs, either each on its own, averaging the scores, or all together with
 * an objective. The seeds of one evaluation run in parallel, on the common
 * fork-join pool (where jenetics also evaluates the population), so the
 * simulations running at once are bounded by the processors. It counts the
 * simulations it runs and how long they take; see
 * {@link #takeSimulationTimes()}.
 */
@Accessors(fluent = true)
public class CalibrationProblem
  implements Problem<SequencedMap<String, Number>, DoubleGene, Double>
{

  /**
   * The scenario being calibrated, from which each candidate derives its own.
   */
  protected final @NonNull Scenario scenario;
  private final @NonNull TemporalAmount duration;
  private final @NonNull ImmutableMap<String, ParameterRange> parameterRanges;
  private final @NonNull ImmutableLongArray seeds;
  private final ToDoubleFunction<Scenario> scoreByCandidate;
  private final LongAdder simulations = new LongAdder();
  private final LongAdder simulationNanos = new LongAdder();
  private final LongAdder buildingNanos = new LongAdder();

  /**
   * A problem that scores each run on its own and averages the scores across
   * seeds.
   *
   * @param scenario        the scenario being calibrated
   * @param duration        how long each simulation runs for
   * @param parameterRanges the range of each calibrated value, by its address
   *                        in the scenario
   * @param evaluator       scores a simulation that has run for
   *                        {@code duration}
   * @param seeds           the seeds every candidate runs with
   * @throws IllegalArgumentException if there are no seeds
   */
  public CalibrationProblem(
    final Scenario scenario,
    final TemporalAmount duration,
    final ImmutableMap<String, ParameterRange> parameterRanges,
    final @NonNull ToDoubleFunction<Simulation> evaluator,
    final ImmutableLongArray seeds
  ) {
    this(
      scenario,
      duration,
      parameterRanges,
      evaluator::applyAsDouble,
      scores ->
        scores
          .stream()
          .mapToDouble(Double::doubleValue)
          .average()
          .orElseThrow(),
      seeds
    );
  }

  /**
   * A problem that scores the runs of all seeds together.
   *
   * @param <T>             the type of what is extracted from a simulation
   * @param scenario        the scenario being calibrated
   * @param duration        how long each simulation runs for
   * @param parameterRanges the range of each calibrated value, by its address
   *                        in the scenario
   * @param extractor       takes what {@code objective} needs out of a
   *                        simulation that has run for {@code duration} and is
   *                        not finished yet; its result must not change when
   *                        the simulation finishes
   * @param objective       turns what was extracted for each seed, in the order
   *                        of {@code seeds}, into the candidate's score
   * @param seeds           the seeds every candidate runs with
   * @throws IllegalArgumentException if there are no seeds
   */
  @SuppressFBWarnings(
    value = "EI_EXPOSE_REP2",
    justification = "The JDK's own amounts, Period and Duration, are immutable"
  )
  public <T> CalibrationProblem(
    final @NonNull Scenario scenario,
    final @NonNull TemporalAmount duration,
    final @NonNull ImmutableMap<String, ParameterRange> parameterRanges,
    final @NonNull Function<Simulation, T> extractor,
    final @NonNull ToDoubleFunction<List<T>> objective,
    final @NonNull ImmutableLongArray seeds
  ) {
    checkArgument(!seeds.isEmpty(), "A calibration needs at least one seed");
    this.scenario = scenario;
    this.duration = duration;
    this.parameterRanges = parameterRanges;
    this.seeds = seeds;
    this.scoreByCandidate = candidate ->
      objective.applyAsDouble(run(candidate, extractor));
  }

  /**
   * Encodes/decodes a genotype of {@code parameterRanges.size()} alleles in
   * {@code [0.0, 1.0]} to/from a map of address to value, each allele
   * through its corresponding entry in {@code parameterRanges}. Computed
   * lazily, once, on first access.
   */
  @Getter(lazy = true)
  private final InvertibleCodec<
    SequencedMap<String, Number>,
    DoubleGene
  > codec = InvertibleCodec.of(
    Genotype.of(DoubleChromosome.of(0.0, 1.0, this.parameterRanges.size())),
    genotype -> {
      final var entries = this.parameterRanges.entrySet().stream().toList();
      final var chromosome = genotype.chromosome();
      return IntStream.range(0, this.parameterRanges.size())
        .mapToObj(i -> {
          final var entry = entries.get(i);
          final ParameterRange range = entry.getValue();
          final double allele = chromosome.get(i).allele();
          return java.util.Map.entry(entry.getKey(), range.decode(allele));
        })
        .collect(
          toMap(
            java.util.Map.Entry::getKey,
            java.util.Map.Entry::getValue,
            (_, b) -> b,
            LinkedHashMap::new
          )
        );
    },
    parameters -> {
      checkArgument(
        parameters.keySet().equals(this.parameterRanges.keySet()),
        "A candidate must have a value for each of %s, but has %s",
        this.parameterRanges.keySet(),
        parameters.keySet()
      );
      // Jenetics takes a gene's upper bound as exclusive, and replaces a
      // candidate that has a gene at that bound with a random one
      return Genotype.of(
        DoubleChromosome.of(
          this.parameterRanges
            .entrySet()
            .stream()
            .mapToDouble(entry ->
              entry.getValue().encode(parameters.get(entry.getKey()))
            )
            .map(allele -> Math.clamp(allele, 0.0, Math.nextDown(1.0)))
            .mapToObj(allele -> DoubleGene.of(allele, 0.0, 1.0))
            .toArray(DoubleGene[]::new)
        )
      );
    }
  );

  /**
   * @return a function that derives a scenario from {@link #scenario} with
   *         the given values, runs it once per seed in {@code seeds}, and
   *         returns the score of those runs
   */
  public Function<SequencedMap<String, Number>, Double> fitness() {
    return this::evaluate;
  }

  /**
   * @return the number of simulations run, and their total time, since the
   *         previous call (or since this problem was created); meant to be read
   *         between generations, when no simulation is running
   */
  public SimulationTimes takeSimulationTimes() {
    return new SimulationTimes(
      simulations.sumThenReset(),
      Duration.ofNanos(simulationNanos.sumThenReset()),
      Duration.ofNanos(buildingNanos.sumThenReset())
    );
  }

  private double evaluate(final SequencedMap<String, Number> parameters) {
    Scenario candidate = scenario;
    for (final var parameter : parameters.entrySet()) {
      candidate = candidate.with(parameter.getKey(), parameter.getValue());
    }
    return scoreByCandidate.applyAsDouble(candidate);
  }

  // The results are in seed order, so the score does not depend on which
  // simulation finishes first
  private <T> List<T> run(
    final Scenario candidate,
    final Function<Simulation, T> extractor
  ) {
    return seeds
      .stream()
      .parallel()
      .mapToObj(seed -> run(candidate, extractor, seed))
      .toList();
  }

  private <T> T run(
    final Scenario candidate,
    final Function<Simulation, T> extractor,
    final long seed
  ) {
    final long start = System.nanoTime();
    try {
      final Simulation simulation = candidate.startNewSimulation(seed);
      buildingNanos.add(System.nanoTime() - start);
      try {
        final TemporalSchedule temporalSchedule =
          simulation.getTemporalSchedule();
        temporalSchedule.stepFor(simulation, duration);
        return extractor.apply(simulation);
      } finally {
        simulation.finish();
      }
    } finally {
      simulations.increment();
      simulationNanos.add(System.nanoTime() - start);
    }
  }

  /**
   * Simulations run over some period, with their total time.
   *
   */
  @Value
  public static final class SimulationTimes {

    /** The number of simulations run. */
    long simulations;

    /** Their total time, from building each one to finishing it. */
    Duration total;

    /** The part of {@code total} spent building them. */
    Duration building;
  }
}
