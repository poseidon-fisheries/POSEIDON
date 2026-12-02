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

package uk.ac.ox.poseidon.fishing.fisheables;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.FisheableGrid;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;

final class CurrentCellFisheableFactoryTest {

  private static final Cell HERE = new Cell(3, 4);
  private static final Cell THERE = new Cell(5, 6);

  @Test
  void isNotAnAgentLevelFactory() {
    assertThat(
      new CurrentCellFisheableFactory<Scope>(
        globally(mock(FisheableGrid.class))
      )
    ).isNotInstanceOf(AgentLevelFactory.class);
  }

  @Test
  void buildsOutsideAnyVesselsScopeAndReadsTheVesselGiven() {
    final Fisheable fisheableHere = mock(Fisheable.class);
    final Fisheable fisheableThere = mock(Fisheable.class);
    final FisheableGrid grid = mock(FisheableGrid.class);
    when(grid.getFisheableCell(HERE)).thenReturn(fisheableHere);
    when(grid.getFisheableCell(THERE)).thenReturn(fisheableThere);
    final Factory<Scope, FisheableGrid> gridFactory = globally(grid);

    final Reporter<Vessel, Object, Fisheable> reporter = resolve(
      new CurrentCellFisheableFactory<>(gridFactory),
      Scope.GLOBAL_SCOPE
    ).get();

    assertThat(reporter.apply(vesselAt(HERE), null)).isSameAs(fisheableHere);
    assertThat(reporter.apply(vesselAt(THERE), null)).isSameAs(fisheableThere);
  }

  private static Vessel vesselAt(final Cell cell) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getCell()).thenReturn(cell);
    return vessel;
  }
}
