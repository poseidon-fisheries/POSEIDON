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
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.Factories.equal;

import org.junit.jupiter.api.Test;

class EqualTest {

  @Test
  void testEqualValueShouldReturnTrue() {
    final Equal<Object, String> equal = new Equal<>((context, _) -> "foo");

    assertThat(equal.apply(null, "foo")).isTrue();
  }

  @Test
  void testDifferentValueShouldReturnFalse() {
    final Equal<Object, String> equal = new Equal<>((context, _) -> "foo");

    assertThat(equal.apply(null, "bar")).isFalse();
  }

  @Test
  void factoryBuildsTheSamePredicateOverALiteralValue() {
    assertThat(
      resolve(equal("foo"), GLOBAL_SCOPE).get().apply(null, "foo")
    ).isTrue();
  }
}
