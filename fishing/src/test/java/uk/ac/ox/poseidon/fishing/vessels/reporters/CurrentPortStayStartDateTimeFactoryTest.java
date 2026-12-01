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
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.currentPortStayStartDateTime;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.ProductStore;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.GivenComponents;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponentScope;
import uk.ac.ox.poseidon.fishing.vessels.VesselScope;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Docked;
import uk.ac.ox.poseidon.geography.ports.Port;

class CurrentPortStayStartDateTimeFactoryTest {

  private static final LocalDateTime STAY_START = LocalDateTime.of(
    2026,
    3,
    10,
    0,
    0
  );

  private final Simulation simulation = mock(Simulation.class);
  private final CurrentPortStayStartDateTimeFactory<VesselComponentScope> factory =
    currentPortStayStartDateTime();

  {
    when(simulation.getProductStore()).thenReturn(new ProductStore());
  }

  private static Vessel vesselDockedSince(final LocalDateTime stayStart) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getProductStore()).thenReturn(new ProductStore());
    when(vessel.getWhereabouts()).thenReturn(
      new Docked(mock(Port.class), stayStart)
    );
    return vessel;
  }

  private VesselComponentScope componentScopeOf(final Vessel vessel) {
    return GivenComponents.componentScopeOf(
      new VesselScope(new SimulationScope(simulation), vessel)
    );
  }

  // Stateless, the reader is global: one serves every vessel, each read
  // from its own whereabouts.
  @Test
  void oneReaderServesEveryVesselWithItsOwnStay() {
    final Vessel first = vesselDockedSince(STAY_START);
    final Vessel second = vesselDockedSince(STAY_START.plusDays(2));
    final Reporter<Vessel, Object, LocalDateTime> reader = factory.get(
      componentScopeOf(first)
    );

    assertThat(factory.get(componentScopeOf(second))).isSameAs(reader);
    assertThat(reader.apply(first, null)).isEqualTo(STAY_START);
    assertThat(reader.apply(second, null)).isEqualTo(STAY_START.plusDays(2));
  }
}
