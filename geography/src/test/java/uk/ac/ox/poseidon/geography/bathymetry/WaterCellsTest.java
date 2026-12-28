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

package uk.ac.ox.poseidon.geography.bathymetry;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.bathymetry.Factories.waterCells;

import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

class WaterCellsTest {

  @Test
  void listsAllWaterCellsIncludingInactiveAndCutOffOnes() {
    final ModelGrid modelGrid = ModelGrid.create(
      3,
      2,
      new Envelope(0, 3, 0, 2)
    ).withActiveCells(List.of(new Cell(0, 0)));
    final BathymetricGrid bathymetricGrid = new DefaultBathymetricGrid(
      modelGrid,
      new double[][] { { -1, 0 }, { 0, 0 }, { -1, -1 } }
    );

    final List<Cell> cells = resolve(
      waterCells(globally(bathymetricGrid)),
      GLOBAL_SCOPE
    )
      .get()
      .apply(null, null);

    assertThat(cells).containsExactlyInAnyOrder(
      new Cell(0, 0),
      new Cell(2, 0),
      new Cell(2, 1)
    );
  }
}
