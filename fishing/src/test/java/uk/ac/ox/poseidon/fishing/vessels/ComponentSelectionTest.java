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

package uk.ac.ox.poseidon.fishing.vessels;

import static java.time.Duration.ofDays;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.schedule.Factories.scheduledByDateTime;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.fleet;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselRegister;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;

import com.badlogic.gdx.ai.btree.Task;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSelector;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.choices.Factories;
import uk.ac.ox.poseidon.fishing.choices.MemoryFactory;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

/**
 * Component selection and teardown as register statements take effect.
 */
class ComponentSelectionTest {

  private static final LocalDateTime START = LocalDateTime.of(2001, 1, 1, 0, 0);
  private static final String COLUMNS = """
  cfr,event,event_start_date,event_end_date,place_of_registration,gear,t1
  """;

  private final PortGrid portGrid = mock(PortGrid.class);
  /** What the components did, in order: their builds and their ends. */
  private final List<String> events = new ArrayList<>();
  /** The memory each build of a behaviour found, in order. */
  private final List<Object> memoriesFound = new ArrayList<>();
  /** A memory shared by the vessel's behaviours. */
  private final MemoryFactory<Object, Object, Cell, Double> memory =
    Factories.numbersByCell();
  private Simulation simulation;
  private Fleet fleet;

  /**
   * Builds a behaviour that runs for {@code days} each time it starts,
   * recording its build, its teardown and the memory it finds.
   */
  private AgentLevelFactory<Vessel, Task<Vessel>> behaviourBuilder(
    final String label,
    final int days
  ) {
    return new AgentLevelFactory<>() {
      @Override
      protected Task<Vessel> newInstance(final AgentScope<Vessel> scope) {
        events.add("build behaviour " + label);
        scope.addTeardown(_ -> events.add("end behaviour " + label));
        memoriesFound.add(resolve(memory, scope).get());
        return new VesselTask() {
          @Override
          public Status execute() {
            return getStatus() == Status.RUNNING
              ? Status.SUCCEEDED
              : runFor(ofDays(days));
          }
        };
      }
    };
  }

  /** Builds a component recording its build and teardown. */
  private AgentLevelFactory<Vessel, Object> componentBuilder(
    final String label
  ) {
    return new AgentLevelFactory<>() {
      @Override
      protected Object newInstance(final AgentScope<Vessel> scope) {
        events.add("build " + label);
        scope.addTeardown(_ -> events.add("end " + label));
        return new Object();
      }
    };
  }

  @BeforeEach
  void stubPorts() {
    final Port port = mock(Port.class);
    Mockito.when(portGrid.getObject("P1")).thenReturn(Optional.of(port));
    Mockito.when(portGrid.getCell(port)).thenReturn(new Cell(1, 1));
  }

  private void startSimulation(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour,
    final ComponentSource<? super AgentScope<Vessel>, ?> gear,
    final String rows
  ) {
    final var fleet = fleet(
      globally(mock(VesselField.class)),
      globally(portGrid)
    );
    final var vesselSpecification = vesselSpecification(
      fleet,
      behaviour,
      gear,
      componentBuilder("hold")
    );
    simulation = Scenario.builder()
      .startingDateTime(dateTime(START))
      .component("fleet", fleet)
      .component("vesselSpecification", vesselSpecification)
      .component(
        "vesselRegister",
        scheduledByDateTime(
          vesselRegister(
            tableFromCsvString(COLUMNS + rows),
            vesselSpecification,
            "cfr",
            "event",
            "event_start_date",
            "place_of_registration",
            List.of("place_of_registration", "gear", "t1"),
            List.of("CEN", "CST", "IMP", "CHA"),
            List.of("MOD"),
            List.of("DES", "EXP", "RET")
          )
        )
      )
      .build()
      .startNewSimulation();
    this.fleet = simulation.getComponent(Fleet.class);
  }

  /** The behaviour chosen by gear, for PS, OTB and LLS, each running a day. */
  private ComponentSelector<Vessel, Task<Vessel>> behaviourByGear() {
    return behaviourByGear(1);
  }

  private ComponentSelector<Vessel, Task<Vessel>> behaviourByGear(
    final int psDays
  ) {
    return selectedBy(
      "gear",
      entry("PS", behaviourBuilder("PS", psDays)),
      entry("OTB", behaviourBuilder("OTB", 1)),
      entry("LLS", behaviourBuilder("LLS", 1))
    );
  }

  /** The gear chosen by gear, for PS, OTB and LLS. */
  private ComponentSelector<Vessel, Object> gearByGear() {
    return selectedBy(
      "gear",
      entry("PS", componentBuilder("gear PS")),
      entry("OTB", componentBuilder("gear OTB")),
      entry("LLS", componentBuilder("gear LLS"))
    );
  }

  /** Steps until {@code dateTime}, excluded. */
  private void stepUntil(final LocalDateTime dateTime) {
    simulation.getTemporalSchedule().stepUntil(simulation, dateTime);
  }

  @Test
  void presentAndAbsentVesselsBuildTheirOwnSelectedGearAtCreation() {
    final var gear = gearByGear();
    startSimulation(
      behaviourBuilder("single", 1),
      gear,
      """
      V1,CEN,2000-01-01,,P1,PS,1
      V2,CEN,2000-01-01,,outside,PS,1
      """
    );
    stepUntil(START.plusSeconds(1));

    final Vessel presentVessel = fleet.getVessel("V1").orElseThrow();
    final Vessel absentVessel = fleet.getVessel("V2").orElseThrow();
    assertThat(presentVessel.isPresent()).isTrue();
    assertThat(absentVessel.isPresent()).isFalse();
    assertThat(events)
      .filteredOn(event -> event.startsWith("build gear "))
      .containsExactly("build gear PS", "build gear PS");

    final var scope = SimulationScope.of(simulation);
    assertThat(
      resolve(gear, AgentScope.of(scope, presentVessel)).get()
    ).isNotSameAs(resolve(gear, AgentScope.of(scope, absentVessel)).get());
  }

  @Test
  void anUnlistedGearValueFailsOnlyWhenItsSelectionIsRead() {
    final var gear = gearByGear();
    startSimulation(
      behaviourBuilder("single", 1),
      gear,
      """
      V1,CEN,2000-01-01,,P1,GNS,1
      """
    );
    stepUntil(START.plusSeconds(1));

    final Vessel vessel = fleet.getVessel("V1").orElseThrow();
    final var scope = AgentScope.of(SimulationScope.of(simulation), vessel);
    final var selection = resolve(gear, scope);
    assertThat(vessel.isPresent()).isTrue();
    assertThatThrownBy(selection::get)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("attribute gear = GNS");
  }

  @Test
  void rowsThatKeepTheChosenValuesBuildNothingNew() {
    startSimulation(
      behaviourByGear(),
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,PS,1
      V1,MOD,2001-01-02,,P1,PS,2
      V1,MOD,2001-01-03,,P1,PS,3
      """
    );
    stepUntil(START.plusDays(4));

    assertThat(
      fleet.getVessel("V1").orElseThrow().getAttributes()
    ).containsEntry("t1", 3);
    assertThat(events).containsExactly(
      "build behaviour PS",
      "build gear PS",
      "build hold"
    );
  }

  @Test
  void aChangedValueBuildsNewSelectionsAndKeepsTheRest() {
    startSimulation(
      behaviourByGear(),
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,PS,1
      V1,MOD,2001-01-03,,P1,OTB,1
      """
    );
    stepUntil(START.plusDays(4));

    assertThat(events).containsExactly(
      "build behaviour PS",
      "build gear PS",
      "build hold",
      "build behaviour OTB",
      "build gear OTB"
    );
  }

  @Test
  void psThenOtbThenPsReusesTheFirstBehaviourAndTheSameMemory() {
    final var behaviour = behaviourByGear();
    startSimulation(
      behaviour,
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,PS,1
      V1,MOD,2001-01-03,,P1,OTB,1
      V1,MOD,2001-01-05,,P1,PS,1
      """
    );
    stepUntil(START.plusDays(1));
    final Vessel vessel = fleet.getVessel("V1").orElseThrow();
    final var selection = resolve(
      behaviour,
      AgentScope.of(SimulationScope.of(simulation), vessel)
    );
    final Task<Vessel> purseSeineBehaviour = selection.get();
    stepUntil(START.plusDays(3));
    assertThat(selection.get()).isNotSameAs(purseSeineBehaviour);

    stepUntil(START.plusDays(6));

    assertThat(selection.get()).isSameAs(purseSeineBehaviour);
    assertThat(events)
      .filteredOn(event -> event.startsWith("build behaviour"))
      .containsExactly("build behaviour PS", "build behaviour OTB");
    assertThat(memoriesFound).hasSize(2).containsOnly(memoriesFound.getFirst());
  }

  @Test
  void vesselBuildsGearAndBehaviourOnlyForTheLastChangeQueuedDuringABehaviourCycle() {
    startSimulation(
      behaviourByGear(10),
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,PS,1
      V1,MOD,2001-01-03,,P1,OTB,1
      V1,MOD,2001-01-05,,P1,LLS,1
      """
    );
    stepUntil(START.plusDays(12));

    assertThat(events)
      .filteredOn(event -> event.startsWith("build"))
      .containsExactly(
        "build behaviour PS",
        "build gear PS",
        "build hold",
        "build behaviour LLS",
        "build gear LLS"
      );
  }

  @Test
  void aValueTheBehaviourDoesNotListKeepsTheVesselAbsentWithWhatItListsUntilItIsListed() {
    startSimulation(
      selectedBy("gear", entry("PS", behaviourBuilder("PS", 1))),
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,GNS,1
      V1,MOD,2001-01-03,,P1,PS,1
      """
    );
    stepUntil(START.plusDays(1));
    final Vessel vessel = fleet.getVessel("V1").orElseThrow();
    assertThat(vessel.isPresent()).isFalse();
    assertThat(events).containsExactly("build hold");

    stepUntil(START.plusDays(2).plusSeconds(1));
    assertThat(vessel.isPresent()).isTrue();
    assertThat(events).containsExactly(
      "build hold",
      "build behaviour PS",
      "build gear PS"
    );
  }

  @Test
  void teardownRunsOnlyAtExitInReverseRegistrationOrder() {
    startSimulation(
      behaviourBuilder("single", 1),
      gearByGear(),
      """
      V1,CEN,2000-01-01,,P1,OTB,1
      V1,MOD,2001-01-02,,P1,PS,1
      V1,MOD,2001-01-03,,outside,PS,1
      V1,RET,2001-01-04,,outside,PS,1
      """
    );
    stepUntil(START.plusDays(3));

    assertThat(fleet.getVessel("V1").orElseThrow().isPresent()).isFalse();
    assertThat(events).containsExactly(
      "build behaviour single",
      "build gear OTB",
      "build hold",
      "build gear PS"
    );

    stepUntil(START.plusDays(4));

    assertThat(events).containsExactly(
      "build behaviour single",
      "build gear OTB",
      "build hold",
      "build gear PS",
      "end gear PS",
      "end hold",
      "end gear OTB",
      "end behaviour single"
    );
  }

  @AfterEach
  void tearDown() {
    if (simulation != null) {
      fleet = null;
      simulation.finish();
    }
  }
}
