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
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ReporterFactory;

/**
 * An {@link AgentLevelFactory} counterpart of {@link Memory}, built via
 * {@link Factories Factories.numbersByCell()/Factories.catchesByCellPartitionedBy(...)}.
 *
 * @param <A> the type of the agents it builds for
 * @param <X> what both the agent and the observations it records offer the
 *            partition rule
 * @param <K> the entry key type
 * @param <M> the remembered type
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MemoryFactory<
  A extends X,
  X,
  K,
  M
> extends AgentLevelFactory<A, Memory<X, K, M>> {

  private final @NonNull ReporterFactory<
    ? super X,
    ? super Void,
    ?
  > partitionRule;

  @Override
  protected Memory<X, K, M> newInstance(final AgentScope<A> scope) {
    return new Memory<>(
      resolve(partitionRule, scope).get(),
      toSupplier(contextualised(scope, partitionRule))
    );
  }
}
