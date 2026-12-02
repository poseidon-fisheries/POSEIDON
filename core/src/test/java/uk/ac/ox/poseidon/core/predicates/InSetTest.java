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
import static uk.ac.ox.poseidon.core.predicates.Factories.in;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.utils.Factories.listOf;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

class InSetTest {

  private final InSet<Object, String> predicate = new InSet<>((context, _) ->
    List.of("a", "b", "c")
  );

  @Test
  void aMemberIsInTheSet() {
    assertThat(predicate.apply(null, "b")).isTrue();
  }

  @Test
  void aNonMemberIsNotInTheSet() {
    assertThat(predicate.apply(null, "z")).isFalse();
  }

  @Test
  void anEmptySetContainsNothing() {
    final InSet<Object, String> empty = new InSet<>((context, _) -> List.of());

    assertThat(empty.apply(null, "a")).isFalse();
  }

  @Test
  void factoryBuildsTheSamePredicateOverAConstantCollection() {
    final ReporterFactory<Scope, Object, Object, Collection<String>> values =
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
  void factoryBuildsThePredicateOverAListOfMembers() {
    final var membership = resolve(
      in(listOf("a", "b", "c")),
      GLOBAL_SCOPE
    ).get();

    assertThat(membership.apply(null, "b")).isTrue();
    assertThat(membership.apply(null, "z")).isFalse();
  }
}
