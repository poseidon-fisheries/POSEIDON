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

package uk.ac.ox.poseidon.core.predicates;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class ContainsTest {

  @Test
  void checksWhetherTheCollectionContainsTheValue() {
    final Contains<Object, String> contains = new Contains<>(
      (context, _) -> "b"
    );

    assertThat(contains.apply(null, List.of("a", "b"))).isTrue();
    assertThat(contains.apply(null, List.of("a", "c"))).isFalse();
  }

  @Test
  void rejectsNaNAndNullLookedUp() {
    final Contains<Object, Double> containsNaN = new Contains<>(
      (context, _) -> Double.NaN
    );
    final Contains<Object, Double> containsNull = new Contains<>(
      (context, _) -> null
    );

    assertThatIllegalArgumentException()
      .isThrownBy(() -> containsNaN.apply(null, List.of(1.0, 2.0)))
      .withMessage("contains can't look up a missing value (NaN).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> containsNull.apply(null, List.of(1.0, 2.0)))
      .withMessage("contains can't look up a missing value (null).");
  }

  @Test
  void doesNotCheckCollectionMembersAndAcceptsInfinities() {
    final Contains<Object, Double> containsOne = new Contains<>(
      (context, _) -> 1.0
    );
    final Contains<Object, Double> containsInfinity = new Contains<>(
      (context, _) -> Double.POSITIVE_INFINITY
    );
    final List<Double> members = List.of(Double.NaN, Double.POSITIVE_INFINITY);

    assertThat(containsOne.apply(null, members)).isFalse();
    assertThat(containsInfinity.apply(null, members)).isTrue();
  }
}
