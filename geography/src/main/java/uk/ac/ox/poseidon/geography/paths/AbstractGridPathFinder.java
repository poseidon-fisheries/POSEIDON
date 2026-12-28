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

package uk.ac.ox.poseidon.geography.paths;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link GridPathFinder} base class. Water and the land cells used by
 * ports are navigable.
 */
@RequiredArgsConstructor
abstract class AbstractGridPathFinder implements GridPathFinder {

  private final BathymetricGrid bathymetricGrid;
  private final Set<Cell> portCells;

  @Override
  public boolean isNavigable(final Cell cell) {
    return isWater(cell) || portCells.contains(cell);
  }

  @Override
  public boolean isWater(final Cell cell) {
    return bathymetricGrid.isWater(cell);
  }

  @Override
  public ModelGrid getModelGrid() {
    return bathymetricGrid.getModelGrid();
  }
}
