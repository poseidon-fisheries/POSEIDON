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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * An agent's memory: separate entries for each partition, the partition being
 * what the memory's partition rule gives. Reading uses the partition the rule
 * gives for the agent at that moment; recording uses the one it gives for the
 * observation recorded, which may differ: a friend's trawl catch is recorded
 * in the trawl partition, even while the agent itself uses a purse seine.
 * Returning to a partition gives its entries again. A memory with a constant
 * rule has one partition.
 * <p>
 * Reading never creates a partition: a partition nothing was recorded in
 * reads as empty, and only recording creates one. A null partition key is a
 * key like any other.
 *
 * @param <X> what both the agent and the observations it records offer the
 *            partition rule, such as their attributes
 * @param <K> the entry key type
 * @param <M> the remembered type
 */
@RequiredArgsConstructor(access = PACKAGE)
public class Memory<X, K, M> {

  // Gives the partition of an observation.
  private final @NonNull Reporter<? super X, ? super Void, ?> partitionRule;
  // Gives the partition the rule gives for the memory's agent when read.
  private final @NonNull Supplier<?> currentPartition;
  private final Map<Object, MutableMemoryEntries<K, M>> partitions =
    new HashMap<>();

  /**
   * Call it again for each read: what it returns follows neither a later
   * change of the agent's partition nor a partition first recorded after the
   * call.
   *
   * @return the entries of the partition chosen by the agent's current
   *         circumstances, empty if nothing was recorded there
   */
  public MemoryEntries<K, M> forCurrentPartition() {
    final MemoryEntries<K, M> entries = partitions.get(currentPartition.get());
    return entries == null ? _ -> {} : entries;
  }

  /**
   * @param observation what is about to be recorded
   * @return the entries of the observation's partition, created if nothing
   *         was recorded there yet
   */
  public MutableMemoryEntries<K, M> forPartitionOf(final X observation) {
    return partitions.computeIfAbsent(
      partitionRule.apply(observation, null),
      _ -> new MutableMemoryEntries<>()
    );
  }
}
