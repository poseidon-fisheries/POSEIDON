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

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of {@link PartitionedMemory},
 * built via {@link Factories#catchesByCellPartitionedBy(ReporterFactory)}.
 * @param <T> the input type
 * @param <P> the partition key type
 * @param <K> the entry key type
 * @param <M> the remembered type
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PartitionedMemoryFactory<
  T,
  P,
  K,
  M
> extends AgentLevelFactory<Vessel, PartitionedMemory<T, P, K, M>> {

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super T,
    ? super Void,
    ? extends P
  > partitionKey;

  @Override
  protected PartitionedMemory<T, P, K, M> newInstance(
    final AgentScope<Vessel> scope
  ) {
    return new PartitionedMemory<>(resolve(partitionKey, scope).get());
  }
}
