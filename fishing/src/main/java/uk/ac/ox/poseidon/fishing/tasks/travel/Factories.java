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

package uk.ac.ox.poseidon.fishing.tasks.travel;

import static uk.ac.ox.poseidon.core.Factories.clock;

import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.fishing.fuel.FuelStations;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * Factories for a vessel's travel-related behavior-tree tasks: refuel, travel,
 * land, end trip.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param fuelTank     the tank to fill
   * @param fuelStations the run's fuel stations, by port
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a {@link Refuel}
   * @see Refuel
   */
  public static RefuelFactory refuel(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends FuelTank
    > fuelTank,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends FuelStations
    > fuelStations
  ) {
    return new RefuelFactory(fuelTank, fuelStations);
  }

  /**
   * @param destination    the destination to travel to, read for the vessel
   *                       when setting off
   * @param engine         the engine that sets the speed and the fuel burned
   * @param fuelTank       the tank the fuel is taken from
   * @param routeFinder    finds the route from the vessel's position to the
   *                       destination's point
   * @param eventPublisher the event publisher to broadcast the arrival
   *                       {@link TravelEvent} on, read for the vessel on
   *                       arrival
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link TravelTo}
   * @see TravelTo
   */
  public static TravelToFactory travelTo(
    final ReporterFactory<
      ? super Vessel,
      ? super Void,
      ? extends Destination
    > destination,
    final ComponentSource<? super AgentScope<Vessel>, ? extends Engine> engine,
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends FuelTank
    > fuelTank,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends RouteFinder
    > routeFinder,
    final ReporterFactory<
      ? super Vessel,
      ? super Void,
      EventPublisher
    > eventPublisher
  ) {
    return new TravelToFactory(
      destination,
      engine,
      fuelTank,
      routeFinder,
      eventPublisher,
      clock()
    );
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link SetDestinationToOrigin}
   * @see SetDestinationToOrigin
   */
  public static SetDestinationToOriginFactory setDestinationToOrigin() {
    return new SetDestinationToOriginFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link DockAtDestination}
   * @see DockAtDestination
   */
  public static DockAtDestinationFactory dockAtDestination() {
    return new DockAtDestinationFactory(clock());
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for an
   *         {@link Undock}, ending a stop mid-trip
   * @see Undock
   */
  public static UndockFactory undock() {
    return new UndockFactory(clock());
  }
}
