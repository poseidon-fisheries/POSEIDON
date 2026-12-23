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

import ec.util.MersenneTwisterFast;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * Epsilon is read on each pick, so a test can drive it
 * without touching the RNG: an epsilon of 0 always exploits and an epsilon of
 * 1 always explores, whatever the seed.
 */
class EpsilonGreedyPickerTest {

  private static final String EXPLORED = "explored";
  private static final String EXPLOITED = "exploited";

  private final MersenneTwisterFast rng = new MersenneTwisterFast(0);
  private final AtomicReference<Double> epsilon = new AtomicReference<>(0.0);

  private EpsilonGreedyPicker<String> picker() {
    return new EpsilonGreedyPicker<>(
      epsilon::get,
      () -> Optional.of(EXPLORED),
      () -> Optional.of(EXPLOITED),
      rng
    );
  }

  @Test
  void epsilonOfZeroAlwaysExploits() {
    assertThat(picker().pick()).contains(EXPLOITED);
  }

  @Test
  void epsilonOfOneAlwaysExplores() {
    epsilon.set(1.0);
    assertThat(picker().pick()).contains(EXPLORED);
  }

  @Test
  void epsilonIsReadOnEachChoice() {
    final EpsilonGreedyPicker<String> picker = picker();
    assertThat(picker.pick()).contains(EXPLOITED);
    epsilon.set(1.0);
    assertThat(picker.pick()).contains(EXPLORED);
  }

  @Test
  void epsilonOutsideTheUnitRangeIsRejectedOnChoice() {
    final EpsilonGreedyPicker<String> picker = picker();
    epsilon.set(1.5);
    assertThatIllegalArgumentException().isThrownBy(picker::pick);
  }

  @Test
  void exploiterWithNothingToOfferFallsBackToExploring() {
    final EpsilonGreedyPicker<String> picker = new EpsilonGreedyPicker<>(
      () -> 0.0,
      () -> Optional.of(EXPLORED),
      Optional::empty,
      rng
    );
    assertThat(picker.pick()).contains(EXPLORED);
  }

  @Test
  void pickerWithNothingToOfferPicksNothing() {
    final EpsilonGreedyPicker<String> picker = new EpsilonGreedyPicker<>(
      () -> 0.0,
      Optional::empty,
      Optional::empty,
      rng
    );
    assertThat(picker.pick()).isEqualTo(Optional.empty());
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
    final EpsilonGreedyPicker<String> picker = new EpsilonGreedyPicker<>(
      () -> 1.0,
      () -> Optional.of(EXPLORED),
      exploiter,
      rng
    );
    assertThat(picker.pick()).contains(EXPLORED);
  }

  @Test
  void explorationReturningNothingDoesNotInvokeTheExploiter() {
    final EpsilonGreedyPicker<String> picker = new EpsilonGreedyPicker<>(
      () -> 1.0,
      Optional::empty,
      () -> {
        throw new AssertionError("exploited after exploration");
      },
      rng
    );
    assertThat(picker.pick()).isEmpty();
  }
}
