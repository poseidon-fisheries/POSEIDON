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
 * A {@link DerivedLevelFactory} for Java's {@link Collectors#mapping}. Built
 * via {@link Factories#mapping(Factory, Factory)}.
 *
 * @param <S> the scope
 * @param <T> the type of the elements collected
 * @param <U> the type of the elements the mapper gives, which the downstream
 *            collector receives
 * @param <R> the type of the result, which the downstream collector builds
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MappingFactory<
  S extends Scope,
  T,
  U,
  R
> extends DerivedLevelFactory<S, Collector<T, ?, R>> {

  private final Factory<
    ? super S,
    ? extends Function<? super T, ? extends U>
  > mapper;

  private final Factory<
    ? super S,
    ? extends Collector<? super U, ?, R>
  > downstreamCollector;

  @Override
  protected Collector<T, ?, R> newInstance(final S scope) {
    final Function<? super T, ? extends U> mapper = resolve(
      this.mapper,
      scope
    ).get();
    final Collector<? super U, ?, R> downstreamCollector = resolve(
      this.downstreamCollector,
      scope
    ).get();
    return Collectors.mapping(mapper, downstreamCollector);
  }
}
