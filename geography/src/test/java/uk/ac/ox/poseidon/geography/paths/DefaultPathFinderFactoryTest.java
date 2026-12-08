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

package uk.ac.ox.poseidon.geography.paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.paths.Factories.pathFinder;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

class DefaultPathFinderFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Simulation otherSimulation = mock(Simulation.class);

  @BeforeEach
  void giveTheMocksComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(otherSimulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void createsOnePathFinderPerSimulation() {
    final DefaultPathFinderFactory factory = pathFinder(
      globally(bathymetricGrid()),
      globally(mock(PortGrid.class)),
      globally(mock(DistanceCalculator.class))
    );

    final GridPathFinder first = resolve(
      factory,
      SimulationScope.of(simulation)
    ).get();
    final GridPathFinder second = resolve(
      factory,
      SimulationScope.of(otherSimulation)
    ).get();

    assertThat(first).isNotSameAs(second);
  }

  @Test
  void reusesPathFinderWithinSimulation() {
    final DefaultPathFinderFactory factory = pathFinder(
      globally(bathymetricGrid()),
      globally(mock(PortGrid.class)),
      globally(mock(DistanceCalculator.class))
    );
    final SimulationScope<Void> scope = SimulationScope.of(simulation);

    final GridPathFinder first = resolve(factory, scope).get();
    final GridPathFinder second = resolve(factory, scope).get();

    assertThat(first).isSameAs(second);
  }

  @Test
  void sharesAccessibleWaterNeighboursBetweenSimulations() {
    final ModelGrid modelGrid = mock(ModelGrid.class);
    final BathymetricGrid bathymetricGrid = mock(BathymetricGrid.class);
    when(bathymetricGrid.getModelGrid()).thenReturn(modelGrid);
    final DefaultPathFinderFactory factory = pathFinder(
      globally(bathymetricGrid),
      globally(mock(PortGrid.class)),
      globally(mock(DistanceCalculator.class))
    );
    final Cell cell = new Cell(1, 1);

    resolve(factory, SimulationScope.of(simulation))
      .get()
      .getAccessibleWaterNeighbours(cell, 1);
    resolve(factory, SimulationScope.of(otherSimulation))
      .get()
      .getAccessibleWaterNeighbours(cell, 1);

    verify(modelGrid, times(1)).getNeighbours(cell, 1);
  }

  private static BathymetricGrid bathymetricGrid() {
    final BathymetricGrid bathymetricGrid = mock(BathymetricGrid.class);
    when(bathymetricGrid.getModelGrid()).thenReturn(mock(ModelGrid.class));
    return bathymetricGrid;
  }
}
