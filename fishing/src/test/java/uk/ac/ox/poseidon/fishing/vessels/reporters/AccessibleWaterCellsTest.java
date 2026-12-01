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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.paths.GridPathFinder;

final class AccessibleWaterCellsTest {

  @Test
  void isTheWaterCellsTheFinderReachesFromTheVesselsCell() {
    final Cell here = new Cell(1, 2);
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getCell()).thenReturn(here);
    final GridPathFinder pathFinder = mock(GridPathFinder.class);
    when(pathFinder.getAccessibleWaterCells(here)).thenReturn(
      ImmutableList.of(new Cell(1, 3), new Cell(2, 2))
    );

    assertThat(
      new AccessibleWaterCells(pathFinder).apply(vessel, null)
    ).containsExactly(new Cell(1, 3), new Cell(2, 2));
  }
}
