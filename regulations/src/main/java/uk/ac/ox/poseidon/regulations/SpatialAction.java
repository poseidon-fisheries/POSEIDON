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

package uk.ac.ox.poseidon.regulations;

import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * An {@link Action} that occupies a location, e.g. for spatially-defined
 * regulations. Start and end points are the same for an instantaneous or
 * stationary action; they differ for one spanning a movement, such as a trip
 * leg.
 */
public interface SpatialAction<G> extends Action<G> {
  /** @return the model grid the action's points are on */
  ModelGrid getModelGrid();

  /** @return where this action starts, as a point on the model grid */
  Double2D getStartPoint();

  /** @return where this action ends, as a point on the model grid */
  Double2D getEndPoint();

  /** @return where this action starts, in longitude and latitude */
  default Coordinate getStartCoordinate() {
    return getModelGrid().toCoordinate(getStartPoint());
  }

  /** @return where this action ends, in longitude and latitude */
  default Coordinate getEndCoordinate() {
    return getModelGrid().toCoordinate(getEndPoint());
  }
}
