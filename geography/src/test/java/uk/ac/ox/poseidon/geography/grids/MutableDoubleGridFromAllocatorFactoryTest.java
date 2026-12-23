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

package uk.ac.ox.poseidon.geography.grids;

import static java.lang.Double.isNaN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.grids.Factories.modelGrid;
import static uk.ac.ox.poseidon.geography.grids.Factories.mutableDoubleGridFromAllocator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.allocators.Allocator;
import uk.ac.ox.poseidon.geography.allocators.FilteredAllocator;

class MutableDoubleGridFromAllocatorFactoryTest {

  private final Simulation firstSimulation = mock(Simulation.class);
  private final Simulation secondSimulation = mock(Simulation.class);

  @BeforeEach
  void setUp() {
    when(firstSimulation.getFactoryComponents()).thenReturn(new Components());
    when(secondSimulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void eachSimulationHasItsOwnGrid() {
    final var factory = mutableDoubleGridFromAllocator(
      modelGrid(1, 0, 2, 0, 2),
      globally((Allocator) _ -> 1.0)
    );

    final var firstGrid = resolve(
      factory,
      SimulationScope.of(firstSimulation)
    ).get();
    final var secondGrid = resolve(
      factory,
      SimulationScope.of(secondSimulation)
    ).get();

    assertThat(firstGrid).isNotSameAs(secondGrid);
  }

  @Test
  void buildsGridFromAllocatorAndPredicateThenAllowsMutation() {
    final ModelGrid modelGrid = ModelGrid.create(
      2,
      2,
      new Envelope(0, 2, 0, 2)
    );
    final MutableDoubleGridFromAllocatorFactory factory =
      new MutableDoubleGridFromAllocatorFactory(
        globally(modelGrid),
        globally(
          new FilteredAllocator(
            cell -> cell.getX() + cell.getY(),
            cell -> !(cell.getX() == 1 && cell.getY() == 0)
          )
        )
      );

    final MutableDoubleGrid grid = resolve(
      factory,
      SimulationScope.of(firstSimulation)
    ).get();

    assertThat(isNaN(grid.getValue(new Cell(1, 0)))).isTrue();
    assertThat(grid.getValue(new Cell(0, 0))).isEqualTo(0.0);
    assertThat(grid.getValue(new Cell(1, 1))).isEqualTo(2.0);

    grid.setValue(new Cell(0, 0), 42.0);
    assertThat(grid.getValue(new Cell(0, 0))).isEqualTo(42.0);
  }
}
