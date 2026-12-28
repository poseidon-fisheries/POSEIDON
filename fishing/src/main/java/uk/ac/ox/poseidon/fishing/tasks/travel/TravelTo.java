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

import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.fishing.travel.TravelRoutes.requireRoute;

import java.time.Duration;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

/**
 * A leaf {@link VesselTask} that moves the vessel along the route found to a
 * destination's point. It acts twice: once on setting off, where it hands the
 * timed route to the vessel's positions and waits until arrival; and once on
 * arriving, where it takes the fuel for the route's length from the tank and
 * broadcasts a {@link TravelEvent}.
 * <p>
 * A vessel already at its destination does not travel: the task succeeds at
 * once, with no timed route, no fuel used and no {@link TravelEvent}.
 */
@RequiredArgsConstructor(access = PACKAGE)
public class TravelTo extends VesselTask {

  private final Reporter<
    ? super Vessel,
    ? super Void,
    ? extends Destination
  > destination;
  private final Supplier<? extends Engine> engine;
  private final Supplier<? extends FuelTank> fuelTank;
  private final RouteFinder routeFinder;
  private final Reporter<
    ? super Vessel,
    ? super Void,
    EventPublisher
  > eventPublisher;
  private final Clock clock;

  private TimedRoute timedRoute;

  /** Clears the active route so the next run resolves a fresh journey. */
  @Override
  public void resetTask() {
    timedRoute = null;
    super.resetTask();
  }

  /**
   * Sets off along the route to the destination when not yet under way, or
   * consumes fuel and broadcasts a {@link TravelEvent} on arrival.
   *
   * @throws IllegalStateException if no route connects the vessel's position
   *                               to the destination's point
   */
  @Override
  public Status execute() {
    final Vessel vessel = getVessel();
    return timedRoute == null ? setOff(vessel) : arrive(vessel);
  }

  private Status setOff(final Vessel vessel) {
    final Double2D destinationPoint = checkNotNull(
      destination.apply(vessel, null)
    ).getPoint();
    final Double2D originPoint = vessel.getPoint();
    final Status status;
    if (originPoint.equals(destinationPoint)) {
      status = SUCCEEDED;
    } else {
      final Route route = requireRoute(
        routeFinder,
        originPoint,
        destinationPoint
      );
      if (route.getTotalLengthInKm() == 0.0) {
        status = SUCCEEDED;
      } else {
        timedRoute = TimedRoute.atSpeed(
          route,
          clock.now(),
          engine.get().getCruisingSpeedInKph()
        );
        vessel.getVesselPositions().moveAlong(vessel, timedRoute);
        status = runFor(
          Duration.between(
            timedRoute.getDepartureDateTime(),
            timedRoute.getArrivalDateTime()
          )
        );
      }
    }
    return status;
  }

  private Status arrive(final Vessel vessel) {
    final TimedRoute completedRoute = timedRoute;
    timedRoute = null;
    fuelTank
      .get()
      .consumeFuel(
        engine.get().getLitresOfFuelConsumedPerKm() *
          completedRoute.getRoute().getTotalLengthInKm()
      );
    eventPublisher
      .apply(vessel, null)
      .broadcast(new TravelEvent(vessel, completedRoute));
    return SUCCEEDED;
  }
}
