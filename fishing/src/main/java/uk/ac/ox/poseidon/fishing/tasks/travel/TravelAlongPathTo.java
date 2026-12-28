/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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
import static com.google.common.base.Preconditions.checkState;
import static lombok.AccessLevel.PACKAGE;

import java.text.MessageFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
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
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.paths.PathFinder;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

/**
 * A leaf {@link VesselTask} that moves the vessel cell by cell along a path from
 * its current cell to the cell of a destination, resolved once at
 * {@link #start()},
 * consuming fuel and taking the travel duration for each hop; broadcasts a
 * {@link TravelEvent} on arrival.
 */
@RequiredArgsConstructor(access = PACKAGE)
public class TravelAlongPathTo extends VesselTask {

  private final Supplier<? extends Engine> engine;
  private final Supplier<? extends FuelTank> fuelTank;
  private final PathFinder<Cell> pathFinder;
  private final DistanceCalculator distanceCalculator;
  private final Reporter<
    ? super Vessel,
    ? super Void,
    ? extends Destination
  > destinationSource;
  private final Reporter<
    ? super Vessel,
    ? super Void,
    EventPublisher
  > eventPublisher;
  private final Clock clock;
  private List<Cell> currentPath;

  private LocalDateTime startDateTime;
  private Cell origin;
  private Cell destination;
  private double cruisingSpeedInKph;
  private double distanceToNextCellInKm;

  /**
   * Clears the remaining path, so the next run resolves it afresh.
   */
  @Override
  public void resetTask() {
    currentPath = null;
    super.resetTask();
  }

  /**
   * Resolves the destination's cell and a path to it from the vessel's
   * current cell.
   *
   * @throws IllegalStateException if no path to the destination exists
   */
  @Override
  public void start() {
    final Vessel vessel = getVessel();
    destination = checkNotNull(destinationSource.apply(vessel, null)).getCell(
      vessel.getPorts()
    );
    startDateTime = clock.now();
    origin = vessel.getCell();
    currentPath = pathFinder
      .getPath(vessel.getCell(), destination)
      .orElseThrow(() ->
        new IllegalStateException(
          MessageFormat.format(
            "No path found from {0} to {1} for vessel {2}.",
            vessel.getCell(),
            destination,
            vessel
          )
        )
      );
    distanceToNextCellInKm = 0;
    cruisingSpeedInKph = engine.get().getCruisingSpeedInKph();
    super.start();
  }

  /**
   * Moves the vessel to the next cell on the path, taking the fuel the engine
   * burned over the hop just completed from the tank. Broadcasts a {@link TravelEvent} and succeeds once the
   * destination is reached; otherwise computes the next hop's distance/duration
   * and reports {@code RUNNING}.
   */
  @Override
  public Status execute() {
    final Vessel vessel = getVessel();
    checkState(
      currentPath.getLast().equals(destination),
      "Current path %s does not match current destination %s for vessel %s.",
      currentPath,
      destination,
      vessel
    );

    fuelTank
      .get()
      .consumeFuel(
        engine.get().getLitresOfFuelConsumedPerKm() * distanceToNextCellInKm
      );

    currentPath = currentPath.subList(1, currentPath.size());
    return currentPath.isEmpty() ? arrive(vessel) : headForNextCell(vessel);
  }

  private Status arrive(final Vessel vessel) {
    eventPublisher
      .apply(vessel, null)
      .broadcast(
        new TravelEvent(
          getVessel(),
          startDateTime,
          clock.now(),
          origin,
          destination
        )
      );
    return SUCCEEDED;
  }

  private Status headForNextCell(final Vessel vessel) {
    final Cell nextCell = currentPath.getFirst();
    final ModelGrid modelGrid = vessel.getVesselPositions().getModelGrid();
    distanceToNextCellInKm = distanceCalculator.distanceInKm(
      vessel.getCell(),
      nextCell
    );
    final Double2D startPoint = vessel.getPoint();
    final Double2D endPoint = modelGrid.toPoint(nextCell);
    final Route route = new Route(
      List.of(startPoint, endPoint),
      List.of(distanceToNextCellInKm)
    );
    final TimedRoute timedRoute = TimedRoute.atSpeed(
      route,
      clock.now(),
      cruisingSpeedInKph
    );
    vessel.getVesselPositions().moveAlong(vessel, timedRoute);
    return runFor(
      Duration.between(
        timedRoute.getDepartureDateTime(),
        timedRoute.getArrivalDateTime()
      )
    );
  }
}
