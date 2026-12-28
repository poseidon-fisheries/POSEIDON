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

package uk.ac.ox.poseidon.fishing.travel;

import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * Shared route lookup for vessel travel and travel-time planning, turning an
 * absent route into an error that reports both places in degrees.
 */
public final class TravelRoutes {

  private TravelRoutes() {}

  /**
   * Finds the route from {@code startPoint} to {@code endPoint} using
   * {@code routeFinder}, or fails naming both points in degrees.
   *
   * @param routeFinder the finder asked for the route
   * @param startPoint  the starting point on the finder's grid
   * @param endPoint    the ending point on the finder's grid
   * @return the route found
   * @throws IllegalStateException if land separates the two points
   */
  public static Route requireRoute(
    final RouteFinder routeFinder,
    final Double2D startPoint,
    final Double2D endPoint
  ) {
    final ModelGrid modelGrid = routeFinder.getModelGrid();
    return routeFinder
      .findRoute(startPoint, endPoint)
      .orElseThrow(() ->
        new IllegalStateException(
          "No route from %s to %s: land separates them.".formatted(
            modelGrid.toCoordinate(startPoint),
            modelGrid.toCoordinate(endPoint)
          )
        )
      );
  }
}
