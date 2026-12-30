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

package uk.ac.ox.poseidon.fishing.choices;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;

/**
 * An {@link AgentLevelFactory} counterpart of {@link MemoryBasedOptionValues},
 * built via {@link Factories#memoryBasedOptionValues(Factory, Factory)} or
 * {@link Factories#memoryBasedOptionValues(Factory)} for remembered returns.
 * @param <A> the type of the agents it builds for
 * @param <O> the option type
 * @param <M> the remembered outcome type
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MemoryBasedOptionValuesFactory<
  A,
  O,
  M
> extends AgentLevelFactory<A, MemoryBasedOptionValues<O, M>> {

  private final Factory<
    ? super AgentScope<A>,
    ? extends Memory<?, O, M>
  > memory;
  // Deliberate absence selects direct reading of remembered Double returns.
  private final Factory<
    ? super AgentScope<A>,
    ? extends Valuation<? super M>
  > valuation;

  @Override
  protected MemoryBasedOptionValues<O, M> newInstance(
    final AgentScope<A> scope
  ) {
    return new MemoryBasedOptionValues<>(
      resolve(memory, scope).get(),
      valuation == null
        ? () -> recollection -> Double.class.cast(recollection).doubleValue()
        : resolve(valuation, scope).get()
    );
  }
}
