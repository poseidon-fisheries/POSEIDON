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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableMap;
import java.util.LinkedHashMap;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for Java's {@link Collectors#groupingBy}, whose
 * groups are collected into an insertion-ordered map and copied to an
 * {@link ImmutableMap}, so its keys are in order of first appearance. Built via
 * {@link Factories#groupingBy(Factory, Factory)}.
 *
 * @param <S> the scope
 * @param <T> the type of the elements collected
 * @param <K> the type of the keys
 * @param <D> the type of each group's value, which the downstream collector
 *            builds
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class GroupingByFactory<
  S extends Scope,
  T,
  K,
  D
> extends DerivedLevelFactory<S, Collector<T, ?, ImmutableMap<K, D>>> {

  private final Factory<
    ? super S,
    ? extends Function<? super T, ? extends K>
  > classifier;

  private final Factory<
    ? super S,
    ? extends Collector<? super T, ?, D>
  > downstreamCollector;

  @Override
  protected Collector<T, ?, ImmutableMap<K, D>> newInstance(final S scope) {
    final Function<? super T, ? extends K> classifier = resolve(
      this.classifier,
      scope
    ).get();
    final Collector<? super T, ?, D> downstreamCollector = resolve(
      this.downstreamCollector,
      scope
    ).get();
    return Collectors.collectingAndThen(
      Collectors.groupingBy(
        classifier,
        LinkedHashMap<K, D>::new,
        downstreamCollector
      ),
      ImmutableMap::copyOf
    );
  }
}
