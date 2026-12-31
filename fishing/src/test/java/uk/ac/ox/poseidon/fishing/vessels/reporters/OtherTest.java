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
import static uk.ac.ox.poseidon.core.functions.Factories.other;
import static uk.ac.ox.poseidon.core.predicates.Factories.condition;
import static uk.ac.ox.poseidon.core.predicates.Factories.equal;
import static uk.ac.ox.poseidon.core.predicates.logical.Factories.allOf;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.homePort;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.vesselIsPresent;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class OtherTest {

  private final Port home = testPort("HOME");
  private final Port elsewhere = testPort("ELSEWHERE");
  // Held here: the scope keeps only a weak reference to its simulation.
  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope scope = SimulationScope.of(simulation);

  @BeforeEach
  void giveTheSimulationItsComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  private static Vessel vessel(final Port homePort, final boolean present) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    when(vessel.isPresent()).thenReturn(present);
    return vessel;
  }

  @Test
  void runsTheReporterForTheOtherVesselAndNotTheContext() {
    final Vessel vessel = vessel(home, true);
    final Vessel otherVessel = vessel(elsewhere, false);

    assertThat(
      resolve(other(vesselIsPresent()), scope).get().apply(vessel, otherVessel)
    ).isFalse();
  }

  @Test
  void relatesTheOtherVesselToTheVesselTheCallIsFor() {
    final Reporter<
      ? super Vessel,
      ? super Vessel,
      Boolean
    > vesselSharesHomePortWithPresentOtherVessel = resolve(
      allOf(
        other(vesselIsPresent()),
        condition(other(homePort()), equal(homePort()))
      ),
      scope
    ).get();
    final Vessel vessel = vessel(home, false);

    assertThat(
      vesselSharesHomePortWithPresentOtherVessel.apply(
        vessel,
        vessel(home, true)
      )
    ).isTrue();
    assertThat(
      vesselSharesHomePortWithPresentOtherVessel.apply(
        vessel,
        vessel(elsewhere, true)
      )
    ).isFalse();
    assertThat(
      vesselSharesHomePortWithPresentOtherVessel.apply(
        vessel,
        vessel(home, false)
      )
    ).isFalse();
  }
}
