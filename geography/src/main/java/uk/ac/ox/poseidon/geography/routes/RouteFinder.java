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

package uk.ac.ox.poseidon.geography.routes;

import java.util.Optional;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * Finds routes between continuous points on a {@link ModelGrid}. Each caller
 * decides whether an empty result is an error.
 * <p>
 * Ownership depends on what the routes depend on: a finder that depends only on
 * its map is nobody's and can be shared across runs on that map, while one that
 * depends on an agent's capabilities or a run's state belongs to that agent or
 * run.
 */
public interface RouteFinder {
  /**
   * Finds a route from {@code startPoint} to {@code endPoint}. From a point to
   * itself on valid terrain, the route has no length.
   *
   * @param startPoint the starting point on the grid
   * @param endPoint   the destination point on the grid
   * @return the route from {@code startPoint} to {@code endPoint}, or empty if
   *         none exists
   */
  Optional<Route> findRoute(Double2D startPoint, Double2D endPoint);

  /** @return the model grid that this finder's points and routes are on */
  ModelGrid getModelGrid();
}
