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

package uk.ac.ox.poseidon.fishing.choices;

import static uk.ac.ox.poseidon.core.Factories.randomNumberGenerator;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Optional;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.trips.FishingTripEndEvent;
import uk.ac.ox.poseidon.geography.Located;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * Factories for a vessel's learned {@link OptionValues}, its {@link Memory} of
 * observations and the rules updating it, and its destination-choice
 * strategies.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param optionSupplier the reporter read on each pick
   * @param <A>            the agent type
   * @param <O>            the option type
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for an
   *         {@link AlwaysPick}
   * @see AlwaysPick
   */
  public static <A, O> AlwaysPickFactory<A, O> alwaysPick(
    final ReporterFactory<? super A, ? super Void, ? extends O> optionSupplier
  ) {
    return new AlwaysPickFactory<>(optionSupplier);
  }

  /**
   * Asks for longitude and latitude with the same context and input.
   *
   * @param modelGrid the grid the coordinate is placed in
   * @param longitude the reporter of the destination's longitude
   * @param latitude  the reporter of the destination's latitude
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link DestinationAtCoordinate}
   * @see DestinationAtCoordinate
   */
  public static <C, T> DestinationAtCoordinateFactory<
    C,
    T
  > destinationAtCoordinate(
    final Factory<? super SimulationScope, ? extends ModelGrid> modelGrid,
    final ReporterFactory<? super C, ? super T, ? extends Double> longitude,
    final ReporterFactory<? super C, ? super T, ? extends Double> latitude
  ) {
    return new DestinationAtCoordinateFactory<>(modelGrid, longitude, latitude);
  }

  /**
   * @param modelGrid the grid the coordinate is placed in
   * @param longitude the longitude of the destination
   * @param latitude  the latitude of the destination
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link DestinationAtCoordinate} at the same coordinate for every
   *         vessel
   * @see DestinationAtCoordinate
   */
  public static DestinationAtCoordinateFactory<
    Object,
    Object
  > destinationAtCoordinate(
    final Factory<? super SimulationScope, ? extends ModelGrid> modelGrid,
    final double longitude,
    final double latitude
  ) {
    return new DestinationAtCoordinateFactory<>(
      modelGrid,
      constant(longitude),
      constant(latitude)
    );
  }

  /**
   * @param alpha the live weight of a new observation, between 0 and 1, read
   *              on each update
   * @param <A>   the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for an
   *         {@link UpdateRule} that is a species-by-species exponential
   *         moving average of {@link uk.ac.ox.poseidon.biology.buckets.Bucket}s
   * @see ExponentialMovingAverageOfBuckets
   */
  public static <A> ExponentialMovingAverageOfBucketsFactory<A> exponentialMovingAverageOfBuckets(
    final ReporterFactory<? super A, ? super Void, Double> alpha
  ) {
    return new ExponentialMovingAverageOfBucketsFactory<>(alpha);
  }

  /**
   * @param alpha the weight of a new observation, between 0 and 1
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for an
   *         {@link UpdateRule} that is a species-by-species exponential
   *         moving average of {@link uk.ac.ox.poseidon.biology.buckets.Bucket}s
   * @see ExponentialMovingAverageOfBuckets
   */
  public static ExponentialMovingAverageOfBucketsFactory<Object> exponentialMovingAverageOfBuckets(
    final double alpha
  ) {
    return exponentialMovingAverageOfBuckets(constant(alpha));
  }

  /**
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link Memory} of numbers by cell, with one partition
   * @see Memory
   */
  public static MemoryFactory<Object, Object, Cell, Double> numbersByCell() {
    return new MemoryFactory<>(constant("all"));
  }

  /**
   * @param partitionRule gives the partition of an observation, and of the
   *                      agent when it reads
   * @param <A>           the type of the agents it builds for
   * @param <X>           what both the agent and its observations offer the
   *                      rule
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link Memory} of catches by cell, partitioned by the rule
   * @see Memory
   */
  public static <A extends X, X> MemoryFactory<
    A,
    X,
    Cell,
    Bucket
  > catchesByCellPartitionedBy(
    final ReporterFactory<? super X, ? super Void, ?> partitionRule
  ) {
    return new MemoryFactory<>(partitionRule);
  }

  /**
   * @param <T> the observed and remembered type
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for the
   *         keep-last-received rule
   * @see KeepLastReceived
   */
  public static <T> KeepLastReceivedFactory<T> keepLastReceived() {
    return new KeepLastReceivedFactory<>();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for the
   *         {@link FishingCell}
   * @see FishingCell
   */
  public static FishingCellFactory fishingCell() {
    return new FishingCellFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for the
   *         {@link RetainedCatch}
   * @see RetainedCatch
   */
  public static RetainedCatchFactory retainedCatch() {
    return new RetainedCatchFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for the
   *         {@link DestinationCell}
   * @see DestinationCell
   */
  public static DestinationCellFactory destinationCell() {
    return new DestinationCellFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for the
   *         {@link ProfitPerHour}
   * @see ProfitPerHour
   */
  public static ProfitPerHourFactory profitPerHour() {
    return new ProfitPerHourFactory();
  }

  /**
   * @param key         extracts the key, or no key to skip an event
   * @param observation extracts the observation
   * @param memory      the memory to record into
   * @param updateRule  folds the observation into the entries
   * @param <A>         the type of the receiving agent
   * @param <K>         the entry key type
   * @param <T>         the observation type
   * @param <M>         the remembered type
   * @return a {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a recorder
   * @see EventRecorder
   */
  public static <A, K, T, M> EventRecorderFactory<
    A,
    FishingActionEvent,
    K,
    T,
    M
  > fishingActionRecorder(
    final ReporterFactory<
      ? super A,
      ? super FishingActionEvent,
      ? extends Optional<K>
    > key,
    final ReporterFactory<
      ? super A,
      ? super FishingActionEvent,
      ? extends T
    > observation,
    final Factory<
      ? super AgentScope<A>,
      ? extends Memory<? super FishingActionEvent, K, M>
    > memory,
    final Factory<
      ? super AgentScope<A>,
      ? extends UpdateRule<? super T, M>
    > updateRule
  ) {
    return new EventRecorderFactory<>(
      FishingActionEvent.class.getName(),
      key,
      observation,
      memory,
      updateRule
    );
  }

  /**
   * @param key         extracts the key, or no key to skip an event
   * @param observation extracts the observation
   * @param memory      the memory to record into
   * @param updateRule  folds the observation into the entries
   * @param <A>         the type of the receiving agent
   * @param <K>         the entry key type
   * @param <T>         the observation type
   * @param <M>         the remembered type
   * @return a {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a recorder
   * @see EventRecorder
   */
  public static <A, K, T, M> EventRecorderFactory<
    A,
    FishingTripEndEvent,
    K,
    T,
    M
  > fishingTripEndRecorder(
    final ReporterFactory<
      ? super A,
      ? super FishingTripEndEvent,
      ? extends Optional<K>
    > key,
    final ReporterFactory<
      ? super A,
      ? super FishingTripEndEvent,
      ? extends T
    > observation,
    final Factory<
      ? super AgentScope<A>,
      ? extends Memory<? super FishingTripEndEvent, K, M>
    > memory,
    final Factory<
      ? super AgentScope<A>,
      ? extends UpdateRule<? super T, M>
    > updateRule
  ) {
    return new EventRecorderFactory<>(
      FishingTripEndEvent.class.getName(),
      key,
      observation,
      memory,
      updateRule
    );
  }

  /**
   * @param optionValues               the values to compare, the agent's own
   * @param optionEligibilityCriterion which options may be selected
   * @param <A>                        the type of the agents it builds for
   * @param <O>                        the option type
   * @return an agent-level factory for a greedy picker
   * @see GreedyPicker
   */
  public static <A, O> GreedyPickerFactory<A, O> greedyPicker(
    final Factory<
      ? super AgentScope<A>,
      ? extends OptionValues<O>
    > optionValues,
    final ReporterFactory<
      ? super A,
      ? super O,
      Boolean
    > optionEligibilityCriterion
  ) {
    return new GreedyPickerFactory<>(
      optionValues,
      optionEligibilityCriterion,
      randomNumberGenerator()
    );
  }

  /**
   * @param optionValues the values to compare without an eligibility filter
   * @param <A>          the type of the agents it builds for
   * @param <O>          the option type
   * @return an agent-level factory for an unfiltered greedy picker
   * @see GreedyPicker
   */
  public static <A, O> GreedyPickerFactory<A, O> greedyPicker(
    final Factory<? super AgentScope<A>, ? extends OptionValues<O>> optionValues
  ) {
    return greedyPicker(optionValues, constant(true));
  }

  /**
   * @param memory    the vessel's remembered outcomes
   * @param valuation values an outcome in the receiver's circumstances
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for
   *         {@link MemoryBasedOptionValues}
   * @see MemoryBasedOptionValues
   */
  public static <A, O, M> MemoryBasedOptionValuesFactory<
    A,
    O,
    M
  > memoryBasedOptionValues(
    final Factory<? super AgentScope<A>, ? extends Memory<?, O, M>> memory,
    final Factory<
      ? super AgentScope<A>,
      ? extends Valuation<? super M>
    > valuation
  ) {
    return new MemoryBasedOptionValuesFactory<>(memory, valuation);
  }

  /**
   * Reads remembered numbers that already express the preference and unit
   * being compared; no identity valuation is exposed to scenario code.
   * @param memory the vessel's remembered returns
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for
   *         {@link MemoryBasedOptionValues} that read remembered worth directly
   * @see MemoryBasedOptionValues
   */
  public static <A, O> MemoryBasedOptionValuesFactory<
    A,
    O,
    Double
  > memoryBasedOptionValues(
    final Factory<? super AgentScope<A>, ? extends Memory<?, O, Double>> memory
  ) {
    return new MemoryBasedOptionValuesFactory<>(memory, null);
  }

  /**
   * @param optionValues the values before cost subtraction
   * @param cost         the cost in the same unit, subtracted once per visited
   *                     option
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for
   *         {@link NetOptionValues}
   * @see NetOptionValues
   */
  public static <A, O> NetOptionValuesFactory<A, O> netOptionValues(
    final Factory<
      ? super AgentScope<A>,
      ? extends OptionValues<O>
    > optionValues,
    final Factory<? super AgentScope<A>, ? extends Cost<? super O>> cost
  ) {
    return new NetOptionValuesFactory<>(optionValues, cost);
  }

  /**
   * @param candidates                 the stable, distinct candidates, read
   *                                   once per pick
   * @param optionEligibilityCriterion which options may be selected
   * @param <A>                        the type of the agents it builds for
   * @param <O>                        the option type
   * @return an agent-level factory for a random picker
   * @see RandomPicker
   */
  public static <A, O> RandomPickerFactory<A, O> randomPicker(
    final ReporterFactory<
      ? super A,
      ? super Void,
      ? extends List<? extends O>
    > candidates,
    final ReporterFactory<
      ? super A,
      ? super O,
      Boolean
    > optionEligibilityCriterion
  ) {
    return new RandomPickerFactory<>(
      candidates,
      optionEligibilityCriterion,
      randomNumberGenerator()
    );
  }

  /**
   * @param candidates the stable, distinct candidates, read once per pick
   * @param <A>        the type of the agents it builds for
   * @param <O>        the option type
   * @return an agent-level factory for an unfiltered random picker
   * @see RandomPicker
   */
  public static <A, O> RandomPickerFactory<A, O> randomPicker(
    final ReporterFactory<
      ? super A,
      ? super Void,
      ? extends List<? extends O>
    > candidates
  ) {
    return randomPicker(candidates, constant(true));
  }

  /**
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param maximumWidening          the live maximum additional radius in
   *                                 cells, read on each pick
   * @param searchCentrePicker       picks the cell whose centre each search
   *                                 starts around; when empty, searches around
   *                                 the agent's position
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<
      ? super A,
      ? super Void,
      Integer
    > searchRadiusSupplier,
    final ReporterFactory<? super A, ? super Void, Integer> maximumWidening,
    final Factory<
      ? super AgentScope<A>,
      ? extends Picker<Cell>
    > searchCentrePicker
  ) {
    return new NearbyCellPickerFactory<>(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      maximumWidening,
      searchCentrePicker,
      randomNumberGenerator()
    );
  }

  /**
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param maximumWidening          the maximum additional radius in cells
   * @param searchCentrePicker       picks the cell whose centre each search
   *                                 starts around; when empty, searches around
   *                                 the agent's position
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<
      ? super A,
      ? super Void,
      Integer
    > searchRadiusSupplier,
    final int maximumWidening,
    final Factory<
      ? super AgentScope<A>,
      ? extends Picker<Cell>
    > searchCentrePicker
  ) {
    return nearbyCellPicker(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      constant(maximumWidening),
      searchCentrePicker
    );
  }

  /**
   * Omitting the maximum widening leaves the search unbounded up to the
   * grid's edge. A scenario can supply a bound to limit the work of finding
   * an eligible cell on a large grid.
   *
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param searchCentrePicker       picks the cell whose centre each search
   *                                 starts around; when empty, searches around
   *                                 the agent's position
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<
      ? super A,
      ? super Void,
      Integer
    > searchRadiusSupplier,
    final Factory<
      ? super AgentScope<A>,
      ? extends Picker<Cell>
    > searchCentrePicker
  ) {
    return nearbyCellPicker(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      null,
      searchCentrePicker
    );
  }

  /**
   * Searches around the agent's current position.
   *
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param maximumWidening          the live maximum additional radius in
   *                                 cells, read on each pick
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<
      ? super A,
      ? super Void,
      Integer
    > searchRadiusSupplier,
    final ReporterFactory<? super A, ? super Void, Integer> maximumWidening
  ) {
    return nearbyCellPicker(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      maximumWidening,
      null
    );
  }

  /**
   * Searches around the agent's current position.
   *
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param maximumWidening          the maximum additional radius in cells
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<
      ? super A,
      ? super Void,
      Integer
    > searchRadiusSupplier,
    final int maximumWidening
  ) {
    return nearbyCellPicker(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      constant(maximumWidening),
      null
    );
  }

  /**
   * Searches around the agent's current position, with widening unbounded up to
   * the grid's edge.
   *
   * @param routeFinder              checks whether the agent can reach each
   *                                 candidate and supplies the grid
   * @param cellEligibilityCriterion which cells may be selected
   * @param searchRadiusSupplier     supplies the starting radius in cells for
   *                                 each search
   * @param <A>                      the type of the agents it builds for
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link NearbyCellPicker}
   * @see NearbyCellPicker
   */
  public static <A extends Located> NearbyCellPickerFactory<A> nearbyCellPicker(
    final Factory<? super AgentScope<A>, ? extends RouteFinder> routeFinder,
    final ReporterFactory<
      ? super A,
      ? super Cell,
      Boolean
    > cellEligibilityCriterion,
    final ReporterFactory<? super A, ? super Void, Integer> searchRadiusSupplier
  ) {
    return nearbyCellPicker(
      routeFinder,
      cellEligibilityCriterion,
      searchRadiusSupplier,
      null,
      null
    );
  }

  /**
   * @param epsilon   the live exploration probability, in [0, 1]
   * @param explorer  the exploration picker
   * @param exploiter the exploitation picker
   * @param <A>       the type of the agents it builds for
   * @param <O>       the option type
   * @return an agent-level factory for epsilon-greedy picking
   * @see EpsilonGreedyPicker
   */
  public static <A, O> EpsilonGreedyPickerFactory<A, O> epsilonGreedyPicker(
    final ReporterFactory<? super A, ? super Void, Double> epsilon,
    final Factory<? super AgentScope<A>, ? extends Picker<O>> explorer,
    final Factory<? super AgentScope<A>, ? extends Picker<O>> exploiter
  ) {
    return new EpsilonGreedyPickerFactory<>(
      epsilon,
      explorer,
      exploiter,
      randomNumberGenerator()
    );
  }

  /**
   * @param epsilon   the exploration probability, in [0, 1]
   * @param explorer  the exploration picker
   * @param exploiter the exploitation picker
   * @param <A>       the type of the agents it builds for
   * @param <O>       the option type
   * @return an agent-level factory for epsilon-greedy picking
   * @see EpsilonGreedyPicker
   */
  public static <A, O> EpsilonGreedyPickerFactory<A, O> epsilonGreedyPicker(
    final double epsilon,
    final Factory<? super AgentScope<A>, ? extends Picker<O>> explorer,
    final Factory<? super AgentScope<A>, ? extends Picker<O>> exploiter
  ) {
    return epsilonGreedyPicker(constant(epsilon), explorer, exploiter);
  }

  /**
   * @param pickers the pickers to try in order
   * @param <A>     the agent type
   * @param <O>     the option type
   * @return an agent-level factory for picking with explicit fallback
   * @see FallbackPicker
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static <A, O> FallbackPickerFactory<A, O> fallbackPicker(
    final Factory<? super AgentScope<A>, ? extends Picker<O>>... pickers
  ) {
    return new FallbackPickerFactory<A, O>(ImmutableList.copyOf(pickers));
  }
}
