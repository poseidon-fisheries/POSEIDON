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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.geography.ports.Port;

class FuelStationsTest {

  private final Port portA = testPort("A");
  private final Port portB = testPort("B");
  private final FuelStation fuelStationA = fuelStation(portA);
  private final FuelStation fuelStationB = fuelStation(portB);

  private static FuelStation fuelStation(final Port port) {
    final FuelStation fuelStation = mock(FuelStation.class);
    when(fuelStation.getPort()).thenReturn(port);
    return fuelStation;
  }

  @Test
  void streamsFuelStationsInTheOrderGiven() {
    final FuelStations fuelStations = new FuelStations(
      List.of(fuelStationB, fuelStationA)
    );

    assertThat(fuelStations.stream()).containsExactly(
      fuelStationB,
      fuelStationA
    );
  }

  @Test
  void findsTheStationOfAPortWithoutScanningEveryStation() {
    final FuelStations fuelStations = new FuelStations(
      List.of(fuelStationA, fuelStationB)
    );
    clearInvocations(fuelStationA, fuelStationB);

    assertThat(fuelStations.fuelStationAt(portA)).isSameAs(fuelStationA);
    verify(fuelStationB, never()).getPort();
  }

  @Test
  void throwsWithoutAStationForThePortAndNamesThePort() {
    final FuelStations fuelStations = new FuelStations(List.of(fuelStationB));

    assertThatThrownBy(() -> fuelStations.fuelStationAt(portA))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(portA.toString());
  }

  @Test
  void refusesTwoStationsAtOnePortAndNamesThePort() {
    final FuelStation duplicateStation = fuelStation(portA);

    assertThatThrownBy(() ->
      new FuelStations(List.of(fuelStationA, duplicateStation))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(portA.toString());
  }
}
