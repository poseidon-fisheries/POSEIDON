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
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.build;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.componentGiving;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.scopeOf;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.vesselHoldIsFull;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.GivenComponents.GivenComponent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;

class VesselHoldIsFilledToTest {

  private final Vessel vessel = mock(Vessel.class);
  private final Hold hold = mock(Hold.class);
  private final GivenComponent<Hold> holdComponent = componentGiving(
    vessel,
    hold
  );

  @Test
  void testsTheProportionReadFromTheInput() {
    when(hold.isFilledTo(0.5)).thenReturn(true);
    final VesselHoldIsFilledTo<Double> holdMeetsInputFillThreshold =
      new VesselHoldIsFilledTo<>(_ -> hold, (_, proportion) -> proportion);

    assertThat(holdMeetsInputFillThreshold.apply(vessel, 0.5)).isTrue();
    assertThat(holdMeetsInputFillThreshold.apply(vessel, 1.0)).isFalse();
  }

  @Test
  void holdsWhenTheVesselsHoldIsFilledToTheThreshold() {
    when(hold.isFilledTo(0.9)).thenReturn(true);

    assertThat(
      new VesselHoldIsFilledTo<>(_ -> hold, (v, _) -> 0.9).apply(vessel, null)
    ).isTrue();
  }

  @Test
  void doesNotHoldWhenTheVesselsHoldIsNotFilledToTheThreshold() {
    when(hold.isFilledTo(0.9)).thenReturn(false);

    assertThat(
      new VesselHoldIsFilledTo<>(_ -> hold, (v, _) -> 0.9).apply(vessel, null)
    ).isFalse();
  }

  @Test
  void readsTheThresholdForTheVesselOnEveryCall() {
    final var threshold = new java.util.concurrent.atomic.AtomicReference<>(
      0.5
    );
    when(hold.isFilledTo(0.5)).thenReturn(true);
    when(hold.isFilledTo(1.0)).thenReturn(false);
    final var filled = new VesselHoldIsFilledTo<>(
      _ -> hold,
      (_, _) -> threshold.get()
    );
    assertThat(filled.apply(vessel, null)).isTrue();

    threshold.set(1.0);

    assertThat(filled.apply(vessel, null)).isFalse();
  }

  @Test
  void aFullHoldIsOneFilledToItsWholeCapacity() {
    when(hold.isFilledTo(1.0)).thenReturn(true);
    build(vessel, holdComponent);

    assertThat(
      resolve(vesselHoldIsFull(holdComponent), scopeOf(vessel))
        .get()
        .apply(vessel, null)
    ).isTrue();
  }
}
