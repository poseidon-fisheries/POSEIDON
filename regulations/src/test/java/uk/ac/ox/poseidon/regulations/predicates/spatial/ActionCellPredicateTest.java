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

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.regulations.predicates.spatial.Factories.actionCellPredicate;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.regulations.ExtendedAction;

class ActionCellPredicateTest {

  @Test
  void checksBothEndpointsOnTheActionsGrid() {
    final ModelGrid grid = ModelGrid.create(
      2,
      2,
      new Envelope(-0.7, -0.3, 40, 42)
    );
    final var action = new ExtendedAction<>(
      new Object(),
      LocalDateTime.of(2026, 1, 1, 0, 0),
      Duration.ofHours(1),
      new Double2D(0.5, 0.5),
      new Double2D(1, 1.5),
      grid
    ) {};
    final var matchesCell = resolve(
      actionCellPredicate(
        globalReporter((Cell cell, Cell endpointCell) ->
          cell.equals(endpointCell)
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(matchesCell.apply(new Cell(0, 0), action)).isTrue();
    assertThat(matchesCell.apply(new Cell(1, 1), action)).isTrue();
    assertThat(matchesCell.apply(new Cell(0, 1), action)).isFalse();
    assertThat(action.getEndCoordinate()).isEqualTo(new Coordinate(-0.5, 40.5));
    // In degrees the boundary rounds into the western cell on this grid.
    assertThat(grid.toCell(action.getEndCoordinate())).isEqualTo(
      new Cell(0, 1)
    );
  }
}
