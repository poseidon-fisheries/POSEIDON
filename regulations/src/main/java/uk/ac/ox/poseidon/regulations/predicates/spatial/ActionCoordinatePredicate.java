/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.regulations.predicates.spatial;

import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.regulations.SpatialAction;

/**
 * Matches a {@link SpatialAction} whose start coordinate or end coordinate
 * satisfies {@code coordinatePredicate}. Contrast with
 * {@link ActionCellPredicate}, which tests against grid cells rather than raw
 * coordinates.
 *
 * @param <C> the type of the context, which is passed on
 */
@RequiredArgsConstructor
public class ActionCoordinatePredicate<C> implements
  Reporter<C, SpatialAction<?>, Boolean> {

  private final Reporter<
    ? super C,
    ? super Coordinate,
    Boolean
  > coordinatePredicate;

  @Override
  public Boolean apply(final C context, final SpatialAction<?> action) {
    return (
      coordinatePredicate.apply(context, action.getStartCoordinate()) ||
      coordinatePredicate.apply(context, action.getEndCoordinate())
    );
  }
}
