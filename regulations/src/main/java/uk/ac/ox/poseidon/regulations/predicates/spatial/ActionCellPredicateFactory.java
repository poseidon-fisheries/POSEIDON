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

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.regulations.SpatialAction;

/**
 * A {@link DerivedLevelFactory} for an {@link ActionCellPredicate}. Built via
 * {@link Factories#actionCellPredicate}.
 *
 * @param <C> the type of the context, which is passed on
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ActionCellPredicateFactory<C> extends ReporterFactory<
  C,
  SpatialAction<?>,
  Boolean
> {

  private final Factory<
    ? super SimulationScope<?>,
    ? extends ModelGrid
  > modelGrid;
  private final ReporterFactory<? super C, ? super Cell, Boolean> cellPredicate;

  @Override
  protected Reporter<C, SpatialAction<?>, Boolean> newInstance(
    final Scope scope
  ) {
    return new ActionCellPredicate<>(
      resolve(modelGrid, scope).get(),
      resolve(cellPredicate, scope).get()
    );
  }
}
