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

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.fishing.choices.MutableMemoryEntriesTest.contents;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class MemoryTest {

  private static final LocalDateTime TIME = LocalDateTime.of(2026, 1, 1, 12, 0);

  private final AtomicReference<String> agentGear = new AtomicReference<>(
    "trawl"
  );
  private final Memory<String, String, Double> memory = new Memory<>(
    (observation, _) -> observation.substring(0, 1),
    () -> agentGear.get().substring(0, 1)
  );

  private void record(
    final String observation,
    final String key,
    final double value
  ) {
    memory
      .forPartitionOf(observation)
      .record(key, value, TIME, new KeepLastReceived<>());
  }

  @Test
  void observationsInTheSamePartitionReachTheSameEntries() {
    record("trawl", "A", 3.0);
    record("seine", "A", 5.0);

    assertThat(memory.forPartitionOf("troll")).isSameAs(
      memory.forPartitionOf("trawl")
    );
    assertThat(contents(memory.forPartitionOf("troll"))).containsExactly(
      Map.entry("A", 3.0)
    );
    assertThat(contents(memory.forPartitionOf("seine"))).containsExactly(
      Map.entry("A", 5.0)
    );
  }

  @Test
  void readingFollowsTheAgentsCurrentPartition() {
    record("trawl", "A", 3.0);
    record("seine", "A", 5.0);

    assertThat(contents(memory.forCurrentPartition())).containsExactly(
      Map.entry("A", 3.0)
    );
    agentGear.set("seine");
    assertThat(contents(memory.forCurrentPartition())).containsExactly(
      Map.entry("A", 5.0)
    );
    agentGear.set("trawl");
    assertThat(memory.forCurrentPartition()).isSameAs(
      memory.forPartitionOf("trawl")
    );
  }

  @Test
  void readingAnUnrecordedPartitionReadsEmptyAndCreatesNothing() {
    record("seine", "A", 5.0);
    agentGear.set("longline");

    final MemoryEntries<String, Double> entriesRead =
      memory.forCurrentPartition();

    assertThat(contents(entriesRead)).isEmpty();
    assertThat(memory.forPartitionOf("longline")).isNotSameAs(entriesRead);
  }

  @Test
  void aCatchRecordedInAnotherPartitionLeavesTheCurrentOneUnchanged() {
    agentGear.set("seine");

    record("trawl", "A", 3.0);

    assertThat(contents(memory.forCurrentPartition())).isEmpty();
    assertThat(contents(memory.forPartitionOf("trawl"))).containsExactly(
      Map.entry("A", 3.0)
    );
  }

  @Test
  void aNullPartitionKeyHasEntriesOfItsOwn() {
    final Memory<String, String, Double> memoryWithNullKeys = new Memory<>(
      (observation, _) -> observation,
      () -> null
    );

    memoryWithNullKeys
      .forPartitionOf(null)
      .record("A", 3.0, TIME, new KeepLastReceived<>());

    assertThat(
      contents(memoryWithNullKeys.forCurrentPartition())
    ).containsExactly(Map.entry("A", 3.0));
    assertThat(contents(memoryWithNullKeys.forPartitionOf("trawl"))).isEmpty();
  }
}
