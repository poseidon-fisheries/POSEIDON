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

import static com.google.common.collect.ImmutableList.toImmutableList;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.NavigableMap;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.ValueFactory;

/**
 * Factories for values and mappings that transform, combine, or look up other
 * values and mappings. A combinator, or a block that takes its input, has one
 * overload per shape: built from values, it gives a value; built from mappings,
 * a mapping. Both mean the same: the value is the mapping, with nothing to map.
 */
@SuppressWarnings({ "Convert2Diamond", "overloads", "varargs" })
public final class Factories {

  private Factories() {}

  /**
   * @param key factory for the mapping that reads the key from the thing
   *            mapped
   * @param map factory for the map to look the key up in
   * @return a {@link ReporterFactory} for a {@link MapLookup} of the key in the
   *         resolved map, which throws if the key has no entry
   * @see MapLookup
   */
  public static <S extends Scope, C, T, K, V> MapLookupFactory<
    S,
    C,
    T,
    K,
    V
  > mapLookup(
    final ReporterFactory<? super S, ? super C, ? super T, ? extends K> key,
    final Factory<? super S, ? extends Map<? super K, ? extends V>> map
  ) {
    return MapLookupFactory.<S, C, T, K, V>builder().key(key).map(map).build();
  }

  /**
   * @param key factory for the value that is the key
   * @param map factory for the map to look the key up in
   * @return a {@link ValueFactory} for a {@link MapLookup} of the key in the
   *         resolved map, made a value by {@link MappingAsValue}, which throws
   *         if the key has no entry
   * @see MapLookup
   */
  public static <S extends Scope, C, K, V> MappingAsValueFactory<
    S,
    C,
    V
  > mapLookup(
    final ValueFactory<? super S, ? super C, ? extends K> key,
    final Factory<? super S, ? extends Map<? super K, ? extends V>> map
  ) {
    return new MappingAsValueFactory<S, C, V>(
      MapLookupFactory.<S, C, Void, K, V>builder()
        .key(new ValueAsMappingFactory<S, C, K>(key))
        .map(map)
        .build()
    );
  }

  /**
   * @param key          factory for the mapping that reads the key from the
   *                     thing mapped
   * @param map          factory for the map to look the key up in
   * @param defaultValue the value to return for a key with no entry
   * @return a {@link ReporterFactory} for a {@link MapLookup} of the key in the
   *         resolved map, which returns {@code defaultValue} if the key has no
   *         entry
   * @see MapLookup
   */
  public static <S extends Scope, C, T, K, V> MapLookupFactory<
    S,
    C,
    T,
    K,
    V
  > mapLookup(
    final ReporterFactory<? super S, ? super C, ? super T, ? extends K> key,
    final Factory<? super S, ? extends Map<? super K, ? extends V>> map,
    final V defaultValue
  ) {
    return MapLookupFactory.<S, C, T, K, V>builder()
      .key(key)
      .map(map)
      .defaultValue(defaultValue)
      .build();
  }

  /**
   * @param key          factory for the value that is the key
   * @param map          factory for the map to look the key up in
   * @param defaultValue the value to return for a key with no entry
   * @return a {@link ValueFactory} for a {@link MapLookup} of the key in the
   *         resolved map, made a value by {@link MappingAsValue}, which returns
   *         {@code defaultValue} if the key has no entry
   * @see MapLookup
   */
  public static <S extends Scope, C, K, V> MappingAsValueFactory<
    S,
    C,
    V
  > mapLookup(
    final ValueFactory<? super S, ? super C, ? extends K> key,
    final Factory<? super S, ? extends Map<? super K, ? extends V>> map,
    final V defaultValue
  ) {
    return new MappingAsValueFactory<S, C, V>(
      MapLookupFactory.<S, C, Void, K, V>builder()
        .key(new ValueAsMappingFactory<S, C, K>(key))
        .map(map)
        .defaultValue(defaultValue)
        .build()
    );
  }

  /**
   * @param key factory for the mapping that reads the key from the thing
   *            mapped
   * @param map factory for the sorted map to look the key up in
   * @return a {@link ReporterFactory} for a {@link FloorMapLookup} of the key
   *         in the resolved map, which gives the entry with the nearest
   *         earlier key and throws if the key is below every entry
   * @see FloorMapLookup
   */
  public static <S extends Scope, C, T, K, V> FloorMapLookupFactory<
    S,
    C,
    T,
    K,
    V
  > floorMapLookup(
    final ReporterFactory<? super S, ? super C, ? super T, ? extends K> key,
    final Factory<? super S, ? extends NavigableMap<? super K, ? extends V>> map
  ) {
    return new FloorMapLookupFactory<S, C, T, K, V>(key, map);
  }

  /**
   * @param key factory for the value that is the key
   * @param map factory for the sorted map to look the key up in
   * @return a {@link ValueFactory} for a {@link FloorMapLookup} of the key in
   *         the resolved map, made a value by {@link MappingAsValue}, which
   *         gives the entry with the nearest earlier key and throws if the key
   *         is below every entry
   * @see FloorMapLookup
   */
  public static <S extends Scope, C, K, V> MappingAsValueFactory<
    S,
    C,
    V
  > floorMapLookup(
    final ValueFactory<? super S, ? super C, ? extends K> key,
    final Factory<? super S, ? extends NavigableMap<? super K, ? extends V>> map
  ) {
    return new MappingAsValueFactory<S, C, V>(
      new FloorMapLookupFactory<S, C, Void, K, V>(
        new ValueAsMappingFactory<S, C, K>(key),
        map
      )
    );
  }

  /**
   * @param map factory for the map to look the value up in
   * @param key the fixed key to look up
   * @return a {@link uk.ac.ox.poseidon.core.RelativeScopeFactory} for the value
   *         found under {@code key} in the resolved map, which throws when
   *         resolved if there is no such entry
   * @see MapEntryFactory
   */
  public static <S extends Scope, K, V> MapEntryFactory<S, K, V> mapEntry(
    final Factory<? super S, ? extends Map<? super K, ? extends V>> map,
    final K key
  ) {
    return MapEntryFactory.<S, K, V>builder().map(map).key(key).build();
  }

  /**
   * @param durations the duration-producing mappings to sum
   * @return a {@link ReporterFactory} for a {@link CombinedDuration} of the
   *         resolved mappings
   * @see CombinedDuration
   */
  @SafeVarargs
  public static <S extends Scope, C, T> CombinedDurationFactory<
    S,
    C,
    T
  > combinedDuration(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super T,
      ? extends Duration
    >... durations
  ) {
    return new CombinedDurationFactory<S, C, T>(
      ImmutableList.copyOf(durations)
    );
  }

  /**
   * @param durations the duration values to sum
   * @return a {@link ValueFactory} for a {@link CombinedDuration} of the
   *         resolved values, made a value by {@link MappingAsValue}
   * @see CombinedDuration
   */
  @SafeVarargs
  public static <S extends Scope, C> MappingAsValueFactory<
    S,
    C,
    Duration
  > combinedDuration(
    final ValueFactory<? super S, ? super C, ? extends Duration>... durations
  ) {
    return new MappingAsValueFactory<S, C, Duration>(
      new CombinedDurationFactory<S, C, Void>(
        Arrays.stream(durations)
          .<
            ReporterFactory<
              ? super S,
              ? super C,
              ? super Void,
              ? extends Duration
            >
          >map(duration -> new ValueAsMappingFactory<S, C, Duration>(duration))
          .collect(toImmutableList())
      )
    );
  }

  /**
   * @param delegate the value that always exists
   * @return a {@link ValueFactory} for a {@link Some} of the resolved delegate:
   *         its value, always present, where a value that may be missing is
   *         expected
   * @see Some
   */
  public static <S extends Scope, C, T> SomeFactory<S, C, T> some(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super Void,
      ? extends T
    > delegate
  ) {
    return new SomeFactory<S, C, T>(delegate);
  }

  /**
   * @param functions the mappings to apply to the same thing and join into one
   *                  key
   * @return a {@link ReporterFactory} for a {@link MultiStringKeyFromFunctions}
   *         of the resolved mappings
   * @see MultiStringKeyFromFunctions
   */
  @SafeVarargs
  public static <S extends Scope, C, T> MultiStringKeyFromFunctionsFactory<
    S,
    C,
    T
  > multiStringKeyFromFunctions(
    final ReporterFactory<? super S, ? super C, ? super T, ?>... functions
  ) {
    return new MultiStringKeyFromFunctionsFactory<S, C, T>(
      ImmutableList.copyOf(functions)
    );
  }

  /**
   * @param functions the values to read and join into one key
   * @return a {@link ValueFactory} for a {@link MultiStringKeyFromFunctions} of
   *         the resolved values, made a value by {@link MappingAsValue}
   * @see MultiStringKeyFromFunctions
   */
  @SafeVarargs
  public static <S extends Scope, C> MappingAsValueFactory<
    S,
    C,
    String
  > multiStringKeyFromFunctions(
    final ValueFactory<? super S, ? super C, ?>... functions
  ) {
    return new MappingAsValueFactory<S, C, String>(
      new MultiStringKeyFromFunctionsFactory<S, C, Void>(
        Arrays.stream(functions)
          .<ReporterFactory<? super S, ? super C, ? super Void, ?>>map(
            function -> new ValueAsMappingFactory<S, C, Object>(function)
          )
          .collect(toImmutableList())
      )
    );
  }

  /**
   * @param number the mapping that reads the number to place
   * @param lowerBounds the intervals' lower bounds, each written as
   *               {@code entry(label, lowerBound)}; an interval runs up to the
   *               next lower bound in numerical order, and the last has no
   *               upper bound
   * @return a {@link ReporterFactory} for an {@link IntervalLabel} of the number
   *         among the given intervals
   * @see IntervalLabel
   */
  @SafeVarargs
  public static <S extends Scope, C, T> IntervalLabelFactory<
    S,
    C,
    T
  > intervalLabel(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super T,
      ? extends Double
    > number,
    final Map.Entry<String, Double>... lowerBounds
  ) {
    return IntervalLabelFactory.<S, C, T>builder()
      .number(number)
      .lowerBoundsByLabel(ImmutableMap.ofEntries(lowerBounds))
      .build();
  }

  /**
   * @param number the value that is the number to place
   * @param lowerBounds the intervals' lower bounds, each written as
   *               {@code entry(label, lowerBound)}; an interval runs up to the
   *               next lower bound in numerical order, and the last has no
   *               upper bound
   * @return a {@link ValueFactory} for an {@link IntervalLabel} of the number
   *         among the given intervals, made a value by {@link MappingAsValue}
   * @see IntervalLabel
   */
  @SafeVarargs
  public static <S extends Scope, C> MappingAsValueFactory<
    S,
    C,
    String
  > intervalLabel(
    final ValueFactory<? super S, ? super C, ? extends Double> number,
    final Map.Entry<String, Double>... lowerBounds
  ) {
    return new MappingAsValueFactory<S, C, String>(
      IntervalLabelFactory.<S, C, Void>builder()
        .number(new ValueAsMappingFactory<S, C, Double>(number))
        .lowerBoundsByLabel(ImmutableMap.ofEntries(lowerBounds))
        .build()
    );
  }
}
