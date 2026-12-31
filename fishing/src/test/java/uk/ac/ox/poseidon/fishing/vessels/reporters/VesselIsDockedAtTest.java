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
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class VesselIsDockedAtTest {

  private final Port port = testPort("P1");
  private final Vessel vessel = mock(Vessel.class);
  private final VesselIsDockedAt<Object> vesselIsDockedAtPort =
    new VesselIsDockedAt<>((vessel, _) -> port);

  @Test
  void testsThePortReadFromTheInput() {
    final Port otherPort = testPort("P2");
    when(vessel.isDockedAt(port)).thenReturn(true);
    final VesselIsDockedAt<Port> vesselIsDockedAtInputPort =
      new VesselIsDockedAt<>((_, candidatePort) -> candidatePort);

    assertThat(vesselIsDockedAtInputPort.apply(vessel, port)).isTrue();
    assertThat(vesselIsDockedAtInputPort.apply(vessel, otherPort)).isFalse();
  }

  @Test
  void holdsForAVesselDockedAtThePort() {
    when(vessel.isDockedAt(port)).thenReturn(true);

    assertThat(vesselIsDockedAtPort.apply(vessel, null)).isTrue();
  }

  @Test
  void doesNotHoldForAVesselNotDockedAtThePort() {
    when(vessel.isDockedAt(port)).thenReturn(false);

    assertThat(vesselIsDockedAtPort.apply(vessel, null)).isFalse();
  }

  @Test
  void throwsWithoutAPortToTestAgainst() {
    final VesselIsDockedAt<Object> vesselIsDockedAtNoPort =
      new VesselIsDockedAt<>((vessel, _) -> null);

    assertThatNullPointerException().isThrownBy(() ->
      vesselIsDockedAtNoPort.apply(vessel, null)
    );
  }
}
