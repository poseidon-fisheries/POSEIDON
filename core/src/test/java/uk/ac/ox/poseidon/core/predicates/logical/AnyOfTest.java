/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.core.predicates.logical;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Reporters combine under the same context and input.
 */
class AnyOfTest {

  private static final Reporter<Object, Object, Boolean> ALWAYS_TRUE = (c, t) ->
    true;
  private static final Reporter<Object, Object, Boolean> ALWAYS_FALSE = (
    c,
    t
  ) -> false;

  @Test
  void mappingIsTrueWhenEveryComponentIs() {
    assertThat(
      new AnyOf<>(ImmutableList.of(ALWAYS_TRUE, ALWAYS_TRUE)).apply(null, "t")
    ).isTrue();
  }

  @Test
  void mappingWithOneTrueComponentAmongFalseOnes() {
    assertThat(
      new AnyOf<>(
        ImmutableList.of(ALWAYS_FALSE, ALWAYS_TRUE, ALWAYS_FALSE)
      ).apply(null, "t")
    ).isEqualTo(true);
  }

  @Test
  void mappingIsFalseWhenEveryComponentIs() {
    assertThat(
      new AnyOf<>(ImmutableList.of(ALWAYS_FALSE, ALWAYS_FALSE)).apply(null, "t")
    ).isFalse();
  }

  @Test
  void mappingWithNoComponents() {
    assertThat(
      new AnyOf<Object, Object>(ImmutableList.of()).apply(null, "t")
    ).isEqualTo(false);
  }

  @Test
  void mappingPassesTheContextAndTheThingToItsComponents() {
    final Reporter<String, String, Boolean> sameAsContext = String::equals;
    assertThat(
      new AnyOf<>(ImmutableList.of(sameAsContext)).apply("a", "a")
    ).isTrue();
    assertThat(
      new AnyOf<>(ImmutableList.of(sameAsContext)).apply("a", "b")
    ).isFalse();
  }
}
