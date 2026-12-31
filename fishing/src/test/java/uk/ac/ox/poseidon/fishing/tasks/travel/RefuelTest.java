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

package uk.ac.ox.poseidon.fishing.tasks.travel;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.tasks.travel.TravelTasks.setTaskObject;
import static uk.ac.ox.poseidon.fishing.tasks.travel.TravelTasks.vesselCruisingAtTenKph;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.util.List;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.fishing.fuel.FuelStation;
import uk.ac.ox.poseidon.fishing.fuel.FuelStations;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class RefuelTest {

  private final TravelTasks travelTasks = new TravelTasks();

  private static final CurrencyUnit EUR = CurrencyUnit.of("EUR");

  private static FuelStation station(
    final Port port,
    final EventManager eventManager
  ) {
    return new FuelStation(
      port,
      "F",
      eventManager,
      ignored -> BigMoney.of(EUR, 2.0),
      60.0
    );
  }

  private Refuel refuelAt(final Vessel vessel, final FuelStations fuelStations)
    throws Exception {
    final Refuel refuel = new Refuel(travelTasks::fuelTank, fuelStations);
    setTaskObject(refuel, vessel);
    return refuel;
  }

  private static Vessel vesselDockedAt(final Port port) {
    final Vessel vessel = vesselCruisingAtTenKph();
    when(vessel.isDocked()).thenReturn(true);
    when(vessel.getPortDockedAt()).thenReturn(port);
    return vessel;
  }

  @Test
  void buysFromTheStationOfThePortItIsDockedAt() throws Exception {
    final Port port = testPort("P1");
    final EventManager eventManager = mock(EventManager.class);
    final EventManager otherStationEventManager = mock(EventManager.class);
    final FuelStations fuelStations = new FuelStations(
      List.of(
        station(testPort("P2"), otherStationEventManager),
        station(port, eventManager)
      )
    );

    refuelAt(vesselDockedAt(port), fuelStations).start();

    verify(eventManager).broadcast(any(FuelStation.Purchase.class));
    verify(otherStationEventManager, never()).broadcast(any());
  }

  @Test
  void aVesselNotDockedIsRejected() throws Exception {
    final FuelStations fuelStations = new FuelStations(List.of());
    final Vessel vessel = vesselCruisingAtTenKph();
    final Refuel refuel = refuelAt(vessel, fuelStations);

    assertThatIllegalStateException()
      .isThrownBy(refuel::start)
      .withMessageContaining("while not docked");
    verify(vessel, never()).getPortDockedAt();
  }
}
