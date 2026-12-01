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

import static uk.ac.ox.poseidon.core.functions.VoidContextConversions.toFunction;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.RelativeScopeFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.regulations.SpatialAction;

/**
 * A {@link RelativeScopeFactory} for an {@link ActionCoordinatePredicate}.
 * Built via {@link Factories#actionCoordinatePredicate}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ActionCoordinatePredicateFactory<S extends Scope>
  extends RelativeScopeFactory<S, Reporter<Object, SpatialAction<?>, Boolean>>
  implements ReporterFactory<S, Object, SpatialAction<?>, Boolean>
{

  private final ReporterFactory<
    ? super S,
    ? super Void,
    ? super Coordinate,
    Boolean
  > coordinatePredicate;

  @Override
  protected Reporter<Object, SpatialAction<?>, Boolean> newInstance(
    final S scope
  ) {
    return new ActionCoordinatePredicate(
      toFunction(coordinatePredicate.get(scope))::apply
    );
  }
}
