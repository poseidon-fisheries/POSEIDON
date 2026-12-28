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

package uk.ac.ox.poseidon.biology.biomass;

import java.util.List;
import lombok.Getter;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.DoubleGrid;
import uk.ac.ox.poseidon.geography.grids.DoubleGridWrapper;

/**
 * The maximum biomass each cell can sustain. A cell whose carrying capacity is
 * zero or {@code NaN} is uninhabitable and excluded from
 * {@code getHabitableCells()}, which growers and diffusers iterate over instead
 * of the full grid.
 */
public class CarryingCapacityGrid extends DoubleGridWrapper {

  /**
   * Active cells with strictly positive carrying capacity, computed once and
   * cached.
   */
  @Getter(lazy = true)
  private final List<Cell> habitableCells = getModelGrid()
    .getActiveCells()
    .stream()
    .filter(cell -> getCarryingCapacity(cell) > 0)
    .toList();

  /** @param grid the carrying capacity of each cell */
  public CarryingCapacityGrid(final DoubleGrid grid) {
    super(grid);
  }

  /** @return the carrying capacity at {@code cell} */
  public double getCarryingCapacity(final Cell cell) {
    return grid.getValue(cell);
  }
}
