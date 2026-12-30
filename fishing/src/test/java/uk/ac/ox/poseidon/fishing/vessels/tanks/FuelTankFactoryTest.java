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

package uk.ac.ox.poseidon.fishing.vessels.tanks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.CUBIC_METRE;
import static tech.units.indriya.unit.Units.LITRE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.quantities.Factories.volumeOf;
import static uk.ac.ox.poseidon.fishing.vessels.tanks.Factories.fuelTank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class FuelTankFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);

  @BeforeEach
  void giveTheMocksComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void createsSimpleFuelTankFromVolumes() {
    final FuelTankFactory factory = fuelTank(
      volumeOf(2.0, CUBIC_METRE),
      volumeOf(0.1255, CUBIC_METRE)
    );

    final FuelTank tank = resolve(factory, componentScope(vessel)).get();

    assertThat(tank).isInstanceOf(SimpleFuelTank.class);
    assertThat(tank.getCapacityInLitres()).isEqualTo(2000.0);
    assertThat(tank.getCurrentFuelInLitres()).isEqualTo(125.5);
  }

  @Test
  void createsOneFuelTankPerVessel() {
    final FuelTankFactory factory = fuelTank(
      volumeOf(100.0, LITRE),
      volumeOf(100.0, LITRE)
    );

    final FuelTank firstTank = resolve(factory, componentScope(vessel)).get();
    final FuelTank secondTank = resolve(
      factory,
      componentScope(otherVessel)
    ).get();

    firstTank.consumeFuel(10.0);

    assertThat(firstTank.getCurrentFuelInLitres()).isEqualTo(90.0);
    assertThat(secondTank.getCurrentFuelInLitres()).isEqualTo(100.0);
  }

  private AgentScope<Vessel> componentScope(final Vessel vessel) {
    return AgentScope.of(SimulationScope.of(simulation), vessel);
  }
}
