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
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.paths.Factories.pathCache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

class DefaultPathCacheFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Simulation otherSimulation = mock(Simulation.class);

  @BeforeEach
  void giveTheMocksComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(otherSimulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void sharesCacheWhenRoutingInputsAreGlobal() {
    final DefaultPathCacheFactory<SimulationScope<?>> factory = pathCache(
      globally(bathymetricGrid()),
      globally(mock(PortGrid.class)),
      globally(mock(DistanceCalculator.class))
    );

    final PathCache<Cell> first = resolve(
      factory,
      SimulationScope.of(simulation)
    ).get();
    final PathCache<Cell> second = resolve(
      factory,
      SimulationScope.of(otherSimulation)
    ).get();

    assertThat(first).isSameAs(second);
  }

  @Test
  void separatesCacheWhenRoutingInputsAreSimulationScoped() {
    final DefaultPathCacheFactory<SimulationScope<?>> factory = pathCache(
      new SimulationBathymetricGridFactory(),
      globally(mock(PortGrid.class)),
      globally(mock(DistanceCalculator.class))
    );

    final PathCache<Cell> first = resolve(
      factory,
      SimulationScope.of(simulation)
    ).get();
    final PathCache<Cell> second = resolve(
      factory,
      SimulationScope.of(otherSimulation)
    ).get();

    assertThat(first).isNotSameAs(second);
  }

  private static BathymetricGrid bathymetricGrid() {
    final BathymetricGrid bathymetricGrid = mock(BathymetricGrid.class);
    when(bathymetricGrid.getModelGrid()).thenReturn(
      ModelGrid.create(1, 1, new Envelope(0, 1, 0, 1))
    );
    return bathymetricGrid;
  }

  private static final class SimulationBathymetricGridFactory
    extends SimulationLevelFactory<BathymetricGrid>
  {

    @Override
    protected BathymetricGrid newInstance(final SimulationScope<Void> scope) {
      return bathymetricGrid();
    }
  }
}
