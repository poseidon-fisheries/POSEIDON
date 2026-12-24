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

package uk.ac.ox.poseidon.geography.allocators;

import java.util.function.ToDoubleFunction;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * Assigns a weight to a grid cell, e.g. to lay out a grid or for weighted
 * random placement. It is nobody's: a rule for the cells, whether its weights
 * are read from data or drawn at random. Built via
 * {@link uk.ac.ox.poseidon.geography.allocators.Factories}.
 */
public interface Allocator extends ToDoubleFunction<Cell> {
  /**
   * @param cell the cell to weigh
   * @return the cell's weight; may be {@link Double#NaN} to mean "excluded"
   */
  double applyAsDouble(final Cell cell);
}
