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

package uk.ac.ox.poseidon.fishing.choices;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A destination at the cell of a coordinate. Its longitude and latitude are
 * both asked with the same context and input.
 *
 * @param <C> the type of the context
 * @param <T> the type of the input
 */
@RequiredArgsConstructor
public class DestinationAtCoordinate<C, T> implements Reporter<C, T, Cell> {

  @NonNull
  private final ModelGrid modelGrid;

  @NonNull
  private final Reporter<? super C, ? super T, ? extends Double> longitude;

  @NonNull
  private final Reporter<? super C, ? super T, ? extends Double> latitude;

  /**
   * @throws IllegalArgumentException if the coordinate falls outside
   *                                  the grid
   */
  @Override
  public Cell apply(final C context, final T argument) {
    final Coordinate coordinate = new Coordinate(
      longitude.apply(context, argument),
      latitude.apply(context, argument)
    );
    modelGrid.checkIsInGrid(coordinate);
    return modelGrid.toCell(coordinate);
  }
}
