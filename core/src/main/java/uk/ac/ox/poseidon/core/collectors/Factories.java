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

import java.util.function.Function;
import java.util.stream.Collector;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Factories for collectors, which mirror Java's
 * {@link java.util.stream.Collectors}, and for the step that applies one to
 * elements. A collector gives an immutable result that keeps arrival order,
 * unless its name states another order.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param classifier          factory for the function deciding which group
   *                            each element joins
   * @param downstreamCollector factory for the collector that builds each
   *                            group's value from its elements
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         collector that gives an immutable map from each key to its group's
   *         value, with keys in order of first appearance
   * @see GroupingByFactory
   */
  public static <S extends Scope, T, K, D> GroupingByFactory<
    S,
    T,
    K,
    D
  > groupingBy(
    final Factory<
      ? super S,
      ? extends Function<? super T, ? extends K>
    > classifier,
    final Factory<
      ? super S,
      ? extends Collector<? super T, ?, D>
    > downstreamCollector
  ) {
    return new GroupingByFactory<>(classifier, downstreamCollector);
  }

  /**
   * @param mapper              factory for the function applied to each element
   *                            before the downstream collector receives it
   * @param downstreamCollector factory for the collector that builds the result
   *                            from the mapped elements
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         collector that maps each element, then collects the result
   * @see MappingFactory
   */
  public static <S extends Scope, T, U, R> MappingFactory<S, T, U, R> mapping(
    final Factory<? super S, ? extends Function<? super T, ? extends U>> mapper,
    final Factory<
      ? super S,
      ? extends Collector<? super U, ?, R>
    > downstreamCollector
  ) {
    return new MappingFactory<>(mapper, downstreamCollector);
  }

  /**
   * Its element type comes only from where it is written, as nothing else
   * fixes it: write it inline, as the downstream collector of the collector
   * that uses it. Assigned to a variable first, its element type widens to
   * {@code Object}.
   *
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         collector that gives an immutable set in arrival order, merging
   *         repeated elements
   * @see ToSetFactory
   */
  public static <S extends Scope, T> ToSetFactory<S, T> toSet() {
    return new ToSetFactory<>();
  }

  /**
   * @param elements  factory for the elements to collect, walked once
   * @param collector factory for the collector that builds the result
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for what the
   *         collector builds from the elements
   * @see CollectFactory
   */
  public static <S extends Scope, T, R> CollectFactory<S, T, R> collect(
    final Factory<? super S, ? extends Iterable<? extends T>> elements,
    final Factory<
      ? super S,
      ? extends Collector<? super T, ?, ? extends R>
    > collector
  ) {
    return new CollectFactory<>(elements, collector);
  }
}
