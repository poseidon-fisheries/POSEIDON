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
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.choices.Factories.*;
import static uk.ac.ox.poseidon.fishing.choices.MutableMemoryEntriesTest.contents;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.scenarioHolding;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.attributes.Factories.stringAttribute;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.HasAttributes;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.fishing.catches.disposition.Disposition;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingOutcome;
import uk.ac.ox.poseidon.fishing.trips.FishingTripEndEvent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class EventRecorderFactoryTest {

  private static final LocalDateTime TIME = LocalDateTime.of(2026, 1, 1, 12, 0);
  private static final Species SPECIES = new Species("A", null, "A");
  private static final Coordinate COORDINATE = new Coordinate(1.5, 41.5);
  private static final Cell CELL = new Cell(3, 4);
  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = newVessel();
  private final Vessel otherVessel = newVessel();
  private final AgentScope<Vessel> scope = AgentScope.of(
    SimulationScope.of(simulation),
    vessel
  );
  private final AgentScope<Vessel> otherScope = AgentScope.of(
    SimulationScope.of(simulation),
    otherVessel
  );
  private final MemoryFactory<
    HasAttributes,
    HasAttributes,
    Cell,
    Bucket
  > memory = catchesByCellPartitionedBy(stringAttribute("gear"));
  private final EventRecorderFactory<
    Vessel,
    FishingActionEvent,
    Cell,
    Bucket,
    Bucket
  > recorder = fishingActionRecorder(
    fishingCell(),
    retainedCatch(),
    memory,
    exponentialMovingAverageOfBuckets(0.5)
  );

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  private static Vessel newVessel() {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getAttributes()).thenReturn(Map.of("gear", "PS"));
    when(vessel.getHomePort()).thenReturn(Optional.of(mock(Port.class)));
    when(vessel.getEventManager()).thenReturn(new SimpleEventManager());
    @SuppressWarnings("unchecked")
    final Positions<Vessel> positions = mock(Positions.class);
    final ModelGrid grid = mock(ModelGrid.class);
    when(vessel.getVesselPositions()).thenReturn(positions);
    when(positions.getModelGrid()).thenReturn(grid);
    when(grid.toCell(COORDINATE)).thenReturn(CELL);
    return vessel;
  }

  private FishingActionEvent event(final String gear, final double kg) {
    when(otherVessel.getAttributes()).thenReturn(Map.of("gear", gear));
    final ExtendedFishingAction action = new ExtendedFishingAction(
      otherVessel,
      TIME.minusHours(1),
      Duration.ofHours(1),
      COORDINATE,
      mock(Gear.class)
    );
    final Bucket retained = Bucket.of(SPECIES, kg);
    return new FishingActionEvent(
      action,
      new FishingOutcome(
        retained,
        new Disposition(retained, Bucket.empty(), Bucket.empty())
      )
    );
  }

  @Test
  void recordsFromTheEventsGridAndGearInTheReceivingVesselsMemory() {
    resolve(recorder, scope).get().receive(event("PS", 10));
    resolve(recorder, scope).get().receive(event("PS", 4));
    final var remembered = contents(
      resolve(memory, scope).get().forCurrentPartition()
    );
    assertThat(remembered.get(CELL).getKg(SPECIES)).isEqualTo(7);
    assertThat(
      contents(resolve(memory, otherScope).get().forCurrentPartition())
    ).isEmpty();
  }

  @Test
  void readsTheKeyAndObservationForTheReceivingVessel() {
    when(vessel.getHomePortCell()).thenReturn(Optional.of(CELL));
    final var recorder = fishingActionRecorder(
      globalReporter((Vessel vessel, FishingActionEvent event) ->
        vessel.getHomePortCell()
      ),
      globalReporter((Vessel vessel, FishingActionEvent event) ->
        Bucket.of(SPECIES, vessel.getHomePortCell().orElseThrow().getX())
      ),
      memory,
      keepLastReceived()
    );

    resolve(recorder, scope).get().receive(event("PS", 10));

    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
        .get(CELL)
        .getKg(SPECIES)
    ).isEqualTo(CELL.getX());
  }

  @Test
  void keepsGearPartitionsAndReturnsToTheOriginalEntries() {
    resolve(recorder, scope).get().receive(event("PS", 10));
    final var ps = resolve(memory, scope).get().forCurrentPartition();
    resolve(recorder, scope).get().receive(event("OTB", 4));
    when(vessel.getAttributes()).thenReturn(Map.of("gear", "OTB"));
    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
        .get(CELL)
        .getKg(SPECIES)
    ).isEqualTo(4);
    when(vessel.getAttributes()).thenReturn(Map.of("gear", "PS"));
    when(vessel.getHomePort()).thenReturn(Optional.of(mock(Port.class)));
    assertThat(resolve(memory, scope).get().forCurrentPartition()).isSameAs(ps);
    assertThat(contents(ps).get(CELL).getKg(SPECIES)).isEqualTo(10);
  }

  @Test
  void recordsAnEmptyCatchAndDoesNotRegisterItself() {
    final var event = event("PS", 0);
    final var listener = resolve(recorder, scope).get();
    vessel.getEventManager().broadcast(event);
    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
    ).isEmpty();
    listener.receive(event);
    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
    ).containsKey(CELL);
    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
        .get(CELL)
        .isEmpty()
    ).isTrue();
  }

  @Test
  void factoryProductsAreSharedWithinOneVesselAndIsolatedBetweenVessels() {
    assertThat(resolve(recorder, scope).get()).isSameAs(
      resolve(recorder, scope).get()
    );
    assertThat(resolve(recorder, scope).get()).isNotSameAs(
      resolve(recorder, otherScope).get()
    );
    final var plain = numbersByCell();
    assertThat(resolve(plain, scope).get()).isSameAs(
      resolve(plain, scope).get()
    );
    assertThat(resolve(plain, scope).get()).isNotSameAs(
      resolve(plain, otherScope).get()
    );
    assertThat(resolve(plain, scope).get()).isNotSameAs(
      resolve(numbersByCell(), scope).get()
    );
  }

  @Test
  void tripEndHelpersInferTheirTypesAndRecordIntoPlainMemory() {
    final var memory = numbersByCell();
    final var recorder = fishingTripEndRecorder(
      destinationCell(),
      profitPerHour(),
      memory,
      keepLastReceived()
    );
    resolve(recorder, scope)
      .get()
      .receive(
        new FishingTripEndEvent(
          vessel,
          TIME,
          ImmutableList.of(CELL),
          ImmutableMap.of(),
          Duration.ofHours(2)
        )
      );

    assertThat(
      contents(resolve(memory, scope).get().forCurrentPartition())
    ).containsExactly(Map.entry(CELL, 0.0));
  }

  @Test
  void tripRecorderFactoryRoundTripsThroughScenarioYaml() {
    final var memory = numbersByCell();
    final var recorder = fishingTripEndRecorder(
      destinationCell(),
      profitPerHour(),
      memory,
      keepLastReceived()
    );
    final var scenario = scenarioHolding(recorder, memory);
    final var yaml = new ScenarioWriter().write(scenario);
    final var loaded = new ScenarioLoader().load(yaml);
    assertThat(new ScenarioWriter().write(loaded)).isEqualTo(yaml);
  }

  @Test
  void actionRecorderFactoryRoundTripsThroughScenarioYaml() {
    final var scenario = scenarioHolding(recorder, memory);
    final var yaml = new ScenarioWriter().write(scenario);
    final var loaded = new ScenarioLoader().load(yaml);
    assertThat(new ScenarioWriter().write(loaded)).isEqualTo(yaml);
  }
}
