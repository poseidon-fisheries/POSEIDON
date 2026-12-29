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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.util.Map;
import java.util.NavigableMap;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for reporters that transform, combine or look up results.
 */
@SuppressWarnings({ "Convert2Diamond", "varargs" })
public final class Factories {

  private Factories() {}

  /**
   * @param key factory for the reporter that reads the key from the input
   * @param map factory for the map to look the key up in
   * @return a {@link DerivedLevelFactory} for a {@link MapLookup} of the key in
   *         the resolved map, which throws if the key has no entry
   * @see MapLookup
   */
  public static <C, T, K, V> MapLookupFactory<C, T, K, V> mapLookup(
    final ReporterFactory<? super C, ? super T, ? extends K> key,
    final Factory<
      ? super SimulationScope<?>,
      ? extends Map<? super K, ? extends V>
    > map
  ) {
    return MapLookupFactory.<C, T, K, V>builder().key(key).map(map).build();
  }

  /**
   * @param key          factory for the reporter that reads the key from the
   *                     input
   * @param map          factory for the map to look the key up in
   * @param defaultValue the value to return for a key with no entry
   * @return a {@link DerivedLevelFactory} for a {@link MapLookup} of the key in
   *         the resolved map, which returns {@code defaultValue} if the key has
   *         no entry
   * @see MapLookup
   */
  public static <C, T, K, V> MapLookupFactory<C, T, K, V> mapLookup(
    final ReporterFactory<? super C, ? super T, ? extends K> key,
    final Factory<
      ? super SimulationScope<?>,
      ? extends Map<? super K, ? extends V>
    > map,
    final V defaultValue
  ) {
    return MapLookupFactory.<C, T, K, V>builder()
      .key(key)
      .map(map)
      .defaultValue(defaultValue)
      .build();
  }

  /**
   * @param key factory for the reporter that reads the key from the input
   * @param map factory for the sorted map to look the key up in
   * @return a {@link DerivedLevelFactory} for a {@link FloorMapLookup} of the
   *         key in the resolved map, which gives the entry with the nearest
   *         earlier key and throws if the key is below every entry
   * @see FloorMapLookup
   */
  public static <C, T, K, V> FloorMapLookupFactory<C, T, K, V> floorMapLookup(
    final ReporterFactory<? super C, ? super T, ? extends K> key,
    final Factory<
      ? super SimulationScope<?>,
      ? extends NavigableMap<? super K, ? extends V>
    > map
  ) {
    return new FloorMapLookupFactory<C, T, K, V>(key, map);
  }

  /**
   * @param map factory for the map to look the value up in
   * @param key the fixed key to look up
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for the value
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
   * @param durations the duration-producing reporters to sum
   * @return a {@link DerivedLevelFactory} for a {@link CombinedDuration} of the
   *         resolved reporters
   * @see CombinedDuration
   */
  @SafeVarargs
  public static <C, T> CombinedDurationFactory<C, T> combinedDuration(
    final ReporterFactory<? super C, ? super T, ? extends Duration>... durations
  ) {
    return new CombinedDurationFactory<C, T>(ImmutableList.copyOf(durations));
  }

  /**
   * @param functions the reporters to apply to the same input and join into
   *                  one key
   * @return a {@link DerivedLevelFactory} for a
   *         {@link MultiStringKeyFromFunctions} of the resolved reporters
   * @see MultiStringKeyFromFunctions
   */
  @SafeVarargs
  public static <C, T> MultiStringKeyFromFunctionsFactory<
    C,
    T
  > multiStringKeyFromFunctions(
    final ReporterFactory<? super C, ? super T, ?>... functions
  ) {
    return new MultiStringKeyFromFunctionsFactory<C, T>(
      ImmutableList.copyOf(functions)
    );
  }

  /**
   * @param number      the reporter that reads the number to place
   * @param lowerBounds the intervals' lower bounds, each written as
   *                    {@code entry(label, lowerBound)}; an interval runs up to
   *                    the next lower bound in numerical order, and the last
   *                    has no upper bound
   * @return a {@link DerivedLevelFactory} for an {@link IntervalLabel} of the
   *         number among the given intervals
   * @see IntervalLabel
   */
  @SafeVarargs
  public static <C, T> IntervalLabelFactory<C, T> intervalLabel(
    final ReporterFactory<? super C, ? super T, ? extends Double> number,
    final Map.Entry<String, Double>... lowerBounds
  ) {
    return IntervalLabelFactory.<C, T>builder()
      .number(number)
      .lowerBoundsByLabel(ImmutableMap.ofEntries(lowerBounds))
      .build();
  }

  /**
   * @param reporter the reporter to run for the other agent
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link Other}
   * @see Other
   */
  public static <A, R> OtherFactory<A, R> other(
    final ReporterFactory<? super A, ? super Void, ? extends R> reporter
  ) {
    return new OtherFactory<A, R>(reporter);
  }
}
