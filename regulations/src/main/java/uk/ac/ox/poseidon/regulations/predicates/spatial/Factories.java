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

package uk.ac.ox.poseidon.regulations.predicates.spatial;

import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * Factories for predicates over a
 * {@link uk.ac.ox.poseidon.regulations.SpatialAction}'s start/end location,
 * either as grid cells or as raw coordinates.
 */
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link ActionCellPredicate}
   * @see ActionCellPredicateFactory
   */
  public static <C> ActionCellPredicateFactory<C> actionCellPredicate(
    final Factory<? super SimulationScope<?>, ? extends ModelGrid> modelGrid,
    final ReporterFactory<? super C, ? super Cell, Boolean> cellPredicate
  ) {
    return new ActionCellPredicateFactory<>(modelGrid, cellPredicate);
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link ActionCoordinatePredicate}
   * @see ActionCoordinatePredicateFactory
   */
  public static <C> ActionCoordinatePredicateFactory<C> actionCoordinatePredicate(
    final ReporterFactory<
      ? super C,
      ? super Coordinate,
      Boolean
    > coordinatePredicate
  ) {
    return new ActionCoordinatePredicateFactory<>(coordinatePredicate);
  }
}
