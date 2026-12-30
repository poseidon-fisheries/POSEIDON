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

import java.util.stream.Collector;
import java.util.stream.StreamSupport;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for whatever a collector builds from the
 * elements of an {@link Iterable}, which it walks once. Built via
 * {@link Factories#collect(Factory, Factory)}.
 * <p>
 * The result can be shared by every simulation when its inputs are global, so
 * it must not change: every collector given here builds an immutable result,
 * and a collector factory written later must too.
 * <p>
 * An iterable may hand out one element object, moved from element to element
 * (a table's rows are one such object). A collector therefore keeps values read
 * from its elements, never the elements themselves: a kept element would be
 * left on the last one.
 *
 * @param <S> the scope
 * @param <T> the type of the elements collected
 * @param <R> the type of the result
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class CollectFactory<
  S extends Scope,
  T,
  R
> extends DerivedLevelFactory<S, R> {

  private final Factory<? super S, ? extends Iterable<? extends T>> elements;

  private final Factory<
    ? super S,
    ? extends Collector<? super T, ?, ? extends R>
  > collector;

  @Override
  protected R newInstance(final S scope) {
    final Iterable<? extends T> elements = resolve(this.elements, scope).get();
    final Collector<? super T, ?, ? extends R> collector = resolve(
      this.collector,
      scope
    ).get();
    return StreamSupport.stream(elements.spliterator(), false).collect(
      collector
    );
  }
}
