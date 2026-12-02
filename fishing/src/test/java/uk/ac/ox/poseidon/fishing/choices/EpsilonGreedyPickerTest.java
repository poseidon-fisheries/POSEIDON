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

package uk.ac.ox.poseidon.fishing.choices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;

import ec.util.MersenneTwisterFast;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * Epsilon is read for the context on each choice, so a test can drive it
 * without touching the RNG: an epsilon of 0 always exploits and an epsilon of
 * 1 always explores, whatever the seed.
 */
class EpsilonGreedyPickerTest {

  private static final String EXPLORED = "explored";
  private static final String EXPLOITED = "exploited";

  private final Vessel vessel = mock(Vessel.class);
  private final MersenneTwisterFast rng = new MersenneTwisterFast(0);
  private final AtomicReference<Double> epsilon = new AtomicReference<>(0.0);

  private EpsilonGreedyPicker<Vessel, String> chooser() {
    return new EpsilonGreedyPicker<>(
      (ignored, _) -> epsilon.get(),
      (ignored, _) -> Optional.of(EXPLORED),
      (ignored, _) -> Optional.of(EXPLOITED),
      rng
    );
  }

  @Test
  void epsilonOfZeroAlwaysExploits() {
    assertThat(chooser().apply(vessel, null)).contains(EXPLOITED);
  }

  @Test
  void epsilonOfOneAlwaysExplores() {
    epsilon.set(1.0);
    assertThat(chooser().apply(vessel, null)).contains(EXPLORED);
  }

  @Test
  void epsilonIsReadOnEachChoice() {
    final EpsilonGreedyPicker<Vessel, String> chooser = chooser();
    assertThat(chooser.apply(vessel, null)).contains(EXPLOITED);
    epsilon.set(1.0);
    assertThat(chooser.apply(vessel, null)).contains(EXPLORED);
  }

  @Test
  void epsilonOutsideTheUnitRangeIsRejectedOnChoice() {
    final EpsilonGreedyPicker<Vessel, String> chooser = chooser();
    epsilon.set(1.5);
    assertThatIllegalArgumentException().isThrownBy(() ->
      chooser.apply(vessel, null)
    );
  }

  @Test
  void exploiterWithNothingToOfferFallsBackToExploring() {
    final EpsilonGreedyPicker<Vessel, String> chooser =
      new EpsilonGreedyPicker<>(
        (ignored, _) -> 0.0,
        (ignored, _) -> Optional.of(EXPLORED),
        (ignored, _) -> Optional.empty(),
        rng
      );
    assertThat(chooser.apply(vessel, null)).contains(EXPLORED);
  }

  @Test
  void chooserWithNothingToOfferPicksNothing() {
    final EpsilonGreedyPicker<Vessel, String> chooser =
      new EpsilonGreedyPicker<>(
        (ignored, _) -> 0.0,
        (ignored, _) -> Optional.empty(),
        (ignored, _) -> Optional.empty(),
        rng
      );
    assertThat(chooser.apply(vessel, null)).isEqualTo(Optional.empty());
  }

  @Test
  void exploringDoesNotVisitOptionValues() {
    final GreedyPicker<String> exploiter = new GreedyPicker<>(
      consumer -> {
        throw new AssertionError("visited values while exploring");
      },
      option -> true,
      rng
    );
    final EpsilonGreedyPicker<Vessel, String> picker =
      new EpsilonGreedyPicker<>(
        (receiver, _) -> 1.0,
        (receiver, _) -> Optional.of(EXPLORED),
        exploiter,
        rng
      );
    assertThat(picker.apply(vessel, null)).contains(EXPLORED);
  }

  @Test
  void explorationReturningNothingDoesNotInvokeTheExploiter() {
    final EpsilonGreedyPicker<Vessel, String> picker =
      new EpsilonGreedyPicker<>(
        (receiver, _) -> 1.0,
        (receiver, _) -> Optional.empty(),
        (receiver, _) -> {
          throw new AssertionError("exploited after exploration");
        },
        rng
      );
    assertThat(picker.apply(vessel, null)).isEmpty();
  }

  @Test
  void passesItsContextToEpsilonAndItsPickers() {
    final Vessel otherVessel = mock(Vessel.class);
    final EpsilonGreedyPicker<Vessel, String> picker =
      new EpsilonGreedyPicker<>(
        (receiver, _) -> receiver == vessel ? 0.0 : 1.0,
        (receiver, _) -> Optional.of(receiver == vessel ? "" : EXPLORED),
        (receiver, _) -> Optional.of(receiver == vessel ? EXPLOITED : ""),
        rng
      );

    assertThat(picker.apply(vessel, null)).contains(EXPLOITED);
    assertThat(picker.apply(otherVessel, null)).contains(EXPLORED);
  }
}
