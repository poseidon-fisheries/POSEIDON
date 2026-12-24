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
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.currentCell;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;

class CurrentCellTest {

  @Test
  void answersForEachVesselItIsGiven() {
    final Vessel first = mock(Vessel.class);
    final Vessel second = mock(Vessel.class);
    when(first.getCell()).thenReturn(new Cell(1, 2));
    when(second.getCell()).thenReturn(new Cell(3, 4));

    final CurrentCell currentCell = new CurrentCell();

    assertThat(currentCell.apply(first, null)).isEqualTo(new Cell(1, 2));
    assertThat(currentCell.apply(second, null)).isEqualTo(new Cell(3, 4));
  }

  @Test
  void everyRunSharesIt() {
    final Simulation simulation = mock(Simulation.class);
    final Simulation otherSimulation = mock(Simulation.class);
    final var factory = currentCell();

    assertThat(resolve(factory, SimulationScope.of(simulation)).get()).isSameAs(
      resolve(factory, SimulationScope.of(otherSimulation)).get()
    );
  }
}
