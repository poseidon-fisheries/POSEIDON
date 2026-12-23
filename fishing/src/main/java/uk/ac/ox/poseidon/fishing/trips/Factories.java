/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.fishing.trips;

import java.time.LocalDateTime;
import uk.ac.ox.poseidon.core.Agent;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.choices.Picker;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * Factories for trip planning, records of trips and reporters about trips and
 * their plans.
 */
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for a
   *         {@link CellWasFishedThisTrip}, shared by every vessel
   * @see CellWasFishedThisTrip
   */
  public static CellWasFishedThisTripFactory cellWasFishedThisTrip() {
    return new CellWasFishedThisTripFactory();
  }

  /**
   * @param initialDestinationPicker        picks the initial destination
   *                                        for a new trip
   * @param departureDateTimeForDestination the departure rule for the chosen
   *                                        destination
   * @param <A>                             the agent type
   * @param <D>                             the destination type
   * @return an {@link AgentLevelFactory} for a {@link BasicTripPlanner}
   * @see BasicTripPlanner
   */
  public static <A, D extends Destination> BasicTripPlannerFactory<
    A,
    D
  > basicTripPlanner(
    final Factory<
      ? super AgentScope<A>,
      ? extends Picker<? extends D>
    > initialDestinationPicker,
    final ReporterFactory<
      ? super AgentScope<A>,
      ? super A,
      ? super D,
      LocalDateTime
    > departureDateTimeForDestination
  ) {
    return new BasicTripPlannerFactory<>(
      initialDestinationPicker,
      departureDateTimeForDestination
    );
  }

  /**
   * @param tripPlanner the planner whose held plan the reporter reads, looked
   *                    up on the agent asked about
   * @param <C>         the type of the agent asked about
   * @param <D>         the destination type
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link PlannedInitialDestination}
   * @see PlannedInitialDestination
   */
  public static <
    C extends Agent,
    D extends Destination
  > PlannedInitialDestinationFactory<C, D> plannedInitialDestination(
    final ComponentSource<
      ? super AgentScope<C>,
      ? extends TripPlanner<? extends TripPlan<? extends D>>
    > tripPlanner
  ) {
    return new PlannedInitialDestinationFactory<>(tripPlanner);
  }

  /**
   * @param tripPlanner the planner whose held plan the reporter reads, looked
   *                    up on the agent asked about
   * @param <C>         the type of the agent asked about
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link PlannedDepartureDateTime}
   * @see PlannedDepartureDateTime
   */
  public static <C extends Agent> PlannedDepartureDateTimeFactory<C> plannedDepartureDateTime(
    final ComponentSource<
      ? super AgentScope<C>,
      ? extends TripPlanner<?>
    > tripPlanner
  ) {
    return new PlannedDepartureDateTimeFactory<>(tripPlanner);
  }

  /**
   * @return an {@link AgentLevelFactory} for a {@link LastFishingTripStart}
   * @see LastFishingTripStart
   */
  public static LastFishingTripStartFactory lastFishingTripStart() {
    return new LastFishingTripStartFactory();
  }
}
