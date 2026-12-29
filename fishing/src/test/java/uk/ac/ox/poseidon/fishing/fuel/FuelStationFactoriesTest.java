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

package uk.ac.ox.poseidon.fishing.fuel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.util.List;
import java.util.stream.Stream;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;

final class FuelStationFactoriesTest {

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);
  private final EventManager eventManager = mock(EventManager.class);
  private final Ports ports = mock(Ports.class);
  private final Port portA = port("A");
  private final Port portB = port("B");

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  private Port port(final String code) {
    final Port port = mock(Port.class);
    when(port.getCode()).thenReturn(code);
    return port;
  }

  @Test
  void createsOneStationPerPortWithTheGivenPriceAndPumpRate() {
    when(ports.stream()).thenReturn(Stream.of(portA, portB));
    final BigMoney price = BigMoney.of(CurrencyUnit.EUR, 1.5);

    final FuelStations fuelStations = resolve(
      new OneFuelStationPerPortFactory(
        globally(ports),
        globalReporter((_, _) -> price),
        20.0,
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(fuelStations.stream())
      .extracting(FuelStation::getPort, FuelStation::getCode)
      .containsExactly(tuple(portA, "A"), tuple(portB, "B"));
    assertThat(fuelStations.fuelStationAt(portA).getPricePerLitre()).isEqualTo(
      price
    );
    assertThat(
      fuelStations.fuelStationAt(portA).getPumpRateInLitresPerMinute()
    ).isEqualTo(20.0);
  }

  @Test
  void buildsFuelStationsInOrder() {
    final FuelStation stationA = mock(FuelStation.class);
    when(stationA.getPort()).thenReturn(portA);
    final FuelStation stationB = mock(FuelStation.class);
    when(stationB.getPort()).thenReturn(portB);

    final FuelStations fuelStations = resolve(
      new FuelStationsFactory(globally(List.of(stationA, stationB))),
      scope
    ).get();

    assertThat(fuelStations.stream()).containsExactly(stationA, stationB);
    assertThat(fuelStations.fuelStationAt(portB)).isSameAs(stationB);
  }
}
