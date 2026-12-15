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

package uk.ac.ox.poseidon.core.collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.collectors.Factories.collect;
import static uk.ac.ox.poseidon.core.collectors.Factories.groupingBy;
import static uk.ac.ox.poseidon.core.collectors.Factories.mapping;
import static uk.ac.ox.poseidon.core.collectors.Factories.toSet;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class CollectorsTest {

  private static final Function<String, Character> FIRST_LETTER_OF_WORD =
    word -> word.charAt(0);
  private static final Function<String, Integer> LENGTH_OF_WORD =
    String::length;

  @Test
  void groupsElementsByClassifierInOrderOfFirstAppearance() {
    final ImmutableMap<Character, ImmutableSet<String>> result = resolve(
      collect(
        globally(List.of("pear", "apple", "plum", "avocado", "peach")),
        groupingBy(globally(FIRST_LETTER_OF_WORD), toSet())
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly(
      Map.entry('p', ImmutableSet.of("pear", "plum", "peach")),
      Map.entry('a', ImmutableSet.of("apple", "avocado"))
    );
  }

  @Test
  void mapsEachElementBeforeTheDownstreamCollectorSeesIt() {
    final ImmutableMap<Character, ImmutableSet<Integer>> result = resolve(
      collect(
        globally(List.of("pear", "apple", "plum", "avocado")),
        groupingBy(
          globally(FIRST_LETTER_OF_WORD),
          mapping(globally(LENGTH_OF_WORD), toSet())
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly(
      Map.entry('p', ImmutableSet.of(4)),
      Map.entry('a', ImmutableSet.of(5, 7))
    );
  }

  @Test
  void aSetKeepsArrivalOrderAndMergesRepeatedElements() {
    final ImmutableSet<String> result = resolve(
      collect(globally(List.of("c", "a", "c", "b", "a")), toSet()),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly("c", "a", "b");
  }

  @Test
  void collectingNothingGivesTheCollectorsEmptyResult() {
    final var groups = resolve(
      collect(
        globally(List.<String>of()),
        groupingBy(globally(FIRST_LETTER_OF_WORD), toSet())
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(groups).isEmpty();
  }

  @Test
  void resultsAreImmutable() {
    final Map<Character, ImmutableSet<String>> groups = resolve(
      collect(
        globally(List.of("pear")),
        groupingBy(globally(FIRST_LETTER_OF_WORD), toSet())
      ),
      GLOBAL_SCOPE
    ).get();

    assertThatThrownBy(() -> groups.put('x', ImmutableSet.of())).isInstanceOf(
      UnsupportedOperationException.class
    );
  }

  @Test
  void collectsAnIterableThatIsNotACollection() {
    final Iterable<String> words = () -> List.of("b", "a", "b").iterator();

    final ImmutableSet<String> result = resolve(
      collect(globally(words), toSet()),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly("b", "a");
  }

  @Test
  void readsValuesFromAnElementObjectMovedFromElementToElement() {
    final StringBuilder cursor = new StringBuilder();
    final Iterable<StringBuilder> elements = () ->
      new Iterator<>() {
        private final Iterator<String> values = List.of(
          "a1",
          "b1",
          "a2"
        ).iterator();

        @Override
        public boolean hasNext() {
          return values.hasNext();
        }

        @Override
        public StringBuilder next() {
          cursor.setLength(0);
          return cursor.append(values.next());
        }
      };
    final Function<StringBuilder, String> prefixOfElement = element ->
      element.substring(0, 1);
    final Function<StringBuilder, String> textOfElement =
      StringBuilder::toString;

    final ImmutableMap<String, ImmutableSet<String>> result = resolve(
      collect(
        globally(elements),
        groupingBy(
          globally(prefixOfElement),
          mapping(globally(textOfElement), toSet())
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly(
      Map.entry("a", ImmutableSet.of("a1", "a2")),
      Map.entry("b", ImmutableSet.of("b1"))
    );
  }
}
