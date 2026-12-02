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

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.Optional;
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
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link DestinationAtCoordinate},
 * built via {@link Factories#destinationAtCoordinate}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class DestinationAtCoordinateFactory<S extends Scope, C>
  extends DerivedLevelFactory<S, Reporter<C, Object, Optional<Cell>>>
  implements ReporterFactory<S, C, Object, Optional<Cell>>
{

  private final Factory<? super S, ? extends ModelGrid> modelGrid;
  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    ? extends Double
  > longitude;
  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    ? extends Double
  > latitude;

  @Override
  protected Reporter<C, Object, Optional<Cell>> newInstance(final S scope) {
    return new DestinationAtCoordinate<>(
      resolve(modelGrid, scope).get(),
      resolve(longitude, scope).get(),
      resolve(latitude, scope).get()
    );
  }
}
