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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.fishing.choices.Factories.catchesByCellPartitionedBy;
import static uk.ac.ox.poseidon.fishing.choices.Factories.numbersByCell;
import static uk.ac.ox.poseidon.fishing.choices.MutableMemoryEntriesTest.contents;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.attributes.Factories.stringAttribute;

import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.HasAttributes;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;

class MemoryFactoriesTest {

  private static final Cell CELL = new Cell(3, 4);
  private static final LocalDateTime TIME = LocalDateTime.of(2026, 1, 1, 12, 0);

  private final Simulation simulation = simulation();
  private final Vessel vesselA = newVessel("PS");
  private final AgentScope<Vessel> scopeA = AgentScope.of(
    SimulationScope.of(simulation),
    vesselA
  );
  private final Vessel vesselB = newVessel("PS");
  private final AgentScope<Vessel> scopeB = AgentScope.of(
    SimulationScope.of(simulation),
    vesselB
  );
  private final Simulation otherSimulation = simulation();
  private final Vessel vesselInOtherSimulation = newVessel("PS");
  private final AgentScope<Vessel> scopeInOtherSimulation = AgentScope.of(
    SimulationScope.of(otherSimulation),
    vesselInOtherSimulation
  );

  private static Simulation simulation() {
    final Simulation simulation = mock(Simulation.class);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    return simulation;
  }

  private static Vessel newVessel(final String gear) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getAttributes()).thenReturn(Map.of("gear", gear));
    return vessel;
  }

  private static HasAttributes observationWithGear(final String gear) {
    final HasAttributes observation = mock(HasAttributes.class);
    when(observation.getAttributes()).thenReturn(Map.of("gear", gear));
    return observation;
  }

  @Test
  void memoryIsOnePerVessel() {
    final var factory = numbersByCell();

    assertThat(resolve(factory, scopeA).get())
      .isNotNull()
      .isSameAs(resolve(factory, scopeA).get());
    assertThat(resolve(factory, scopeA).get()).isNotSameAs(
      resolve(factory, scopeB).get()
    );
    assertThat(resolve(factory, scopeA).get()).isNotSameAs(
      resolve(factory, scopeInOtherSimulation).get()
    );
  }

  @Test
  void plainMemoryHasOnePartition() {
    final var memory = resolve(numbersByCell(), scopeA).get();

    memory
      .forPartitionOf(observationWithGear("OTB"))
      .record(CELL, 2.0, TIME, new KeepLastReceived<>());

    assertThat(contents(memory.forCurrentPartition())).containsExactly(
      Map.entry(CELL, 2.0)
    );
  }

  @Test
  void theRuleIsReadForTheMemorysOwnVessel() {
    final var factory = catchesByCellPartitionedBy(stringAttribute("gear"));
    final var memory = resolve(factory, scopeA).get();
    final Bucket bucket = Bucket.of(new Species("A", null, "A"), 1);
    memory
      .forPartitionOf(observationWithGear("OTB"))
      .record(CELL, bucket, TIME, new KeepLastReceived<>());

    when(vesselB.getAttributes()).thenReturn(Map.of("gear", "OTB"));

    assertThat(contents(memory.forCurrentPartition())).isEmpty();

    when(vesselA.getAttributes()).thenReturn(Map.of("gear", "OTB"));

    assertThat(contents(memory.forCurrentPartition())).containsExactly(
      Map.entry(CELL, bucket)
    );
    assertThat(
      contents(resolve(factory, scopeB).get().forCurrentPartition())
    ).isEmpty();
  }

  @Test
  void separateMemoryFactoriesGiveSeparateMemories() {
    final var writer = catchesByCellPartitionedBy(stringAttribute("gear"));
    final var reader = catchesByCellPartitionedBy(stringAttribute("gear"));

    assertThat(resolve(writer, scopeA).get()).isNotSameAs(
      resolve(reader, scopeA).get()
    );
  }
}
