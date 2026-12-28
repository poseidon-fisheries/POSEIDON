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

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.TUESDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.Factories.in;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

class InTest {

  private final In<Object, String> predicate = new In<>((context, _) ->
    List.of("a", "b", "c")
  );

  @Test
  void aMemberIsInTheCollection() {
    assertThat(predicate.apply(null, "b")).isTrue();
  }

  @Test
  void aNonMemberIsNotInTheCollection() {
    assertThat(predicate.apply(null, "z")).isFalse();
  }

  @Test
  void anEmptyCollectionContainsNothing() {
    final In<Object, String> emptyCollectionPredicate = new In<>((context, _) ->
      List.of()
    );

    assertThat(emptyCollectionPredicate.apply(null, "a")).isFalse();
  }

  @Test
  void factoryBuildsTheSamePredicateOverAConstantCollection() {
    final ReporterFactory<Object, Object, Collection<String>> values =
      globalReporter((context, _) -> List.of("a", "b", "c"));

    assertThat(
      resolve(in(values), GLOBAL_SCOPE).get().apply(null, "a")
    ).isTrue();
  }

  @Test
  void factoryBuildsTheSamePredicateOverAConstantFactory() {
    final Factory<Scope, Collection<String>> values = globally(
      List.of("a", "b", "c")
    );

    assertThat(
      resolve(in(values), GLOBAL_SCOPE).get().apply(null, "b")
    ).isTrue();
  }

  @Test
  void matchesOnlyTheGivenStrings() {
    final var membership = resolve(in("a", "b", "c"), GLOBAL_SCOPE).get();

    assertThat(membership.apply(null, "a")).isTrue();
    assertThat(membership.apply(null, "c")).isTrue();
    assertThat(membership.apply(null, "z")).isFalse();
  }

  @Test
  void matchesOnlyTheSingleGivenValue() {
    final var membership = resolve(in("a"), GLOBAL_SCOPE).get();

    assertThat(membership.apply(null, "a")).isTrue();
    assertThat(membership.apply(null, "b")).isFalse();
  }

  @Test
  void matchesOnlyTheGivenEnums() {
    final var membership = resolve(in(SUNDAY, MONDAY), GLOBAL_SCOPE).get();

    assertThat(membership.apply(null, SUNDAY)).isTrue();
    assertThat(membership.apply(null, MONDAY)).isTrue();
    assertThat(membership.apply(null, TUESDAY)).isFalse();
  }

  @Test
  void matchesOnlyTheGivenIntegers() {
    final var membership = resolve(in(1, 3), GLOBAL_SCOPE).get();

    assertThat(membership.apply(null, 1)).isTrue();
    assertThat(membership.apply(null, 3)).isTrue();
    assertThat(membership.apply(null, 2)).isFalse();
  }

  @Test
  void matchesOnlyTheGivenDoubles() {
    final var membership = resolve(in(1.0, 2.5), GLOBAL_SCOPE).get();

    assertThat(membership.apply(null, 1.0)).isTrue();
    assertThat(membership.apply(null, 2.5)).isTrue();
    assertThat(membership.apply(null, 2.0)).isFalse();
  }

  @Test
  void rejectsNaNAndNullLookedUp() {
    final In<Object, Double> numbers = new In<>((context, _) ->
      List.of(1.0, 2.0)
    );

    assertThatIllegalArgumentException()
      .isThrownBy(() -> numbers.apply(null, Double.NaN))
      .withMessage(
        "in can't look up a missing value (NaN)." +
          " A rule that can meet missing values must exclude them first."
      );
    assertThatIllegalArgumentException()
      .isThrownBy(() -> numbers.apply(null, null))
      .withMessage(
        "in can't look up a missing value (null)." +
          " A rule that can meet missing values must exclude them first."
      );
  }

  @Test
  void doesNotCheckCollectionMembersAndAcceptsInfinities() {
    final In<Object, Double> numbersWithNaNAndInfinity = new In<>(
      (context, _) -> List.of(Double.NaN, Double.POSITIVE_INFINITY)
    );

    assertThat(numbersWithNaNAndInfinity.apply(null, 1.0)).isFalse();
    assertThat(
      numbersWithNaNAndInfinity.apply(null, Double.POSITIVE_INFINITY)
    ).isTrue();
  }
}
