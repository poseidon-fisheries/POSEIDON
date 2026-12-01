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

package uk.ac.ox.poseidon.geography.predicates;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * A yes/no reporter of cells, whatever the context, that delegates to a
 * resolved {@link BathymetricGrid}'s {@code isActiveWater} check. Built via
 * {@link Factories#isActiveWaterCell(uk.ac.ox.poseidon.core.Factory)} in this
 * package.
 */
@RequiredArgsConstructor
public class IsActiveWaterCell implements Reporter<Object, Cell, Boolean> {

  @NonNull
  private final BathymetricGrid bathymetricGrid;

  @Override
  public Boolean apply(final Object context, final Cell cell) {
    return bathymetricGrid.isActiveWater(cell);
  }
}
