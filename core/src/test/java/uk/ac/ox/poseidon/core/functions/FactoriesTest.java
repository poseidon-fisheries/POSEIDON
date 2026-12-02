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

package uk.ac.ox.poseidon.core.functions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.Factories.combinedDuration;
import static uk.ac.ox.poseidon.core.functions.Factories.floorMapLookup;
import static uk.ac.ox.poseidon.core.functions.Factories.mapEntry;
import static uk.ac.ox.poseidon.core.functions.Factories.mapLookup;
import static uk.ac.ox.poseidon.core.functions.Factories.multiStringKeyFromFunctions;
import static uk.ac.ox.poseidon.core.functions.Factories.some;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Reporter combinators pass their context and input to their components.
 */
class FactoriesTest {

  /** The length of the context, a string. */
  private final ReporterFactory<Scope, String, Object, Integer> contextLength =
    globalReporter((context, _) -> context.length());

  /** The input, an integer, plus the length of the context. */
  private final ReporterFactory<Scope, String, Integer, Integer> plusLength =
    globalReporter((context, i) -> i + context.length());

  /** Names of a few numbers. */
  private final Factory<Scope, Map<Integer, String>> names = globally(
    Map.of(3, "three", 5, "five")
  );

  @Test
  void aLookupFindsTheReportedKey() {
    final Reporter<String, Integer, String> mapping = resolve(
      mapLookup(plusLength, names),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("ab", 3)).isEqualTo("five");
    assertThatThrownBy(() -> mapping.apply("ab", 2))
      .isInstanceOf(NoSuchElementException.class)
      .hasMessageContaining("4");
  }

  @Test
  void aLookupFallsBackOnItsDefault() {
    final Reporter<String, Integer, String> mapping = resolve(
      mapLookup(plusLength, names, "none"),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("ab", 3)).isEqualTo("five");
    assertThat(mapping.apply("ab", 2)).isEqualTo("none");
  }

  /** A series of names, from 3 and from 5 on. */
  private final Factory<Scope, NavigableMap<Integer, String>> series = globally(
    new TreeMap<>(Map.of(3, "three", 5, "five"))
  );

  @Test
  void aFloorLookupFindsTheNearestEarlierEntry() {
    final Reporter<String, Integer, String> mapping = resolve(
      floorMapLookup(plusLength, series),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("ab", 1)).isEqualTo("three");
    assertThat(mapping.apply("ab", 2)).isEqualTo("three");
    assertThat(mapping.apply("ab", 3)).isEqualTo("five");
    assertThat(mapping.apply("ab", 10)).isEqualTo("five");
    assertThatThrownBy(() -> mapping.apply("ab", 0))
      .isInstanceOf(NoSuchElementException.class)
      .hasMessageContaining("2");
  }

  @Test
  void aFloorLookupReturnsAnEntrysNullValue() {
    final NavigableMap<Integer, String> map = new TreeMap<>();
    map.put(2, null);

    final Reporter<String, Object, String> reporter = resolve(
      floorMapLookup(contextLength, globally(map)),
      GLOBAL_SCOPE
    ).get();
    assertThat(reporter.apply("abc", null)).isNull();
  }

  @Test
  void aFloorLookupWorksOnDates() {
    final Factory<Scope, NavigableMap<LocalDate, String>> prices = globally(
      new TreeMap<>(
        Map.of(
          LocalDate.of(2026, 1, 1),
          "low",
          LocalDate.of(2026, 7, 1),
          "high"
        )
      )
    );
    final Reporter<String, LocalDate, String> mapping = resolve(
      floorMapLookup(
        globalReporter((String context, LocalDate date) -> date),
        prices
      ),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("", LocalDate.of(2026, 3, 15))).isEqualTo("low");
    assertThat(mapping.apply("", LocalDate.of(2026, 7, 1))).isEqualTo("high");
    assertThatThrownBy(() -> mapping.apply("", LocalDate.of(2025, 12, 31)))
      .isInstanceOf(NoSuchElementException.class)
      .hasMessageContaining("2025-12-31");
  }

  /** A map with an entry whose value is null. */
  private final Factory<Scope, Map<Integer, String>> withNullValue = globally(
    Collections.singletonMap(2, null)
  );

  @Test
  void aLookupReturnsAnEntrysNullValueRatherThanItsDefault() {
    final Reporter<String, Object, String> reporter = resolve(
      mapLookup(contextLength, withNullValue, "none"),
      GLOBAL_SCOPE
    ).get();
    assertThat(reporter.apply("ab", null)).isNull();
    assertThat(reporter.apply("abc", null)).isEqualTo("none");
  }

  @Test
  void aLookupWithoutDefaultReturnsAnEntrysNullValue() {
    final Reporter<String, Object, String> reporter = resolve(
      mapLookup(contextLength, withNullValue),
      GLOBAL_SCOPE
    ).get();
    assertThat(reporter.apply("ab", null)).isNull();
  }

  @Test
  void anEntryWithANullValueIsFoundWhenResolved() {
    assertThat(
      resolve(mapEntry(withNullValue, 2), GLOBAL_SCOPE).get()
    ).isNull();
  }

  @Test
  void anEntryIsFoundWhenResolved() {
    assertThat(resolve(mapEntry(names, 3), GLOBAL_SCOPE).get()).isEqualTo(
      "three"
    );
  }

  @Test
  void aMissingEntryThrowsWhenResolved() {
    final var entry = mapEntry(names, 4);
    assertThatThrownBy(() -> resolve(entry, GLOBAL_SCOPE).get())
      .isInstanceOf(NoSuchElementException.class)
      .hasMessageContaining("4");
  }

  @Test
  void reportedDurationsAddUp() {
    final ReporterFactory<Scope, String, Integer, Duration> hours =
      globalReporter((context, i) -> Duration.ofHours(i + context.length()));
    final Reporter<String, Integer, Duration> mapping = resolve(
      combinedDuration(hours, constant(globally(Duration.ofHours(2)))),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("a", 1)).isEqualTo(Duration.ofHours(4));
  }

  @Test
  void someAlwaysHoldsTheDelegatesResult() {
    final Reporter<String, Object, Optional<Integer>> reporter = resolve(
      some(contextLength),
      GLOBAL_SCOPE
    ).get();

    assertThat(reporter.apply("abc", null)).contains(3);
  }

  @Test
  void aKeyJoinsTheReportedResults() {
    final Reporter<String, Integer, String> mapping = resolve(
      multiStringKeyFromFunctions(plusLength, constant("x")),
      GLOBAL_SCOPE
    ).get();
    assertThat(mapping.apply("a", 1)).isEqualTo(
      uk.ac.ox.poseidon.core.utils.Utils.multiStringKey(2, "x")
    );
  }
}
