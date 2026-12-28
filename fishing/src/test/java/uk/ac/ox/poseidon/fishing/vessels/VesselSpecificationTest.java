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

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.google.common.collect.ImmutableList;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Test;
import sim.engine.SimState;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Docked;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.positions.Positions;

class VesselSpecificationTest {

  private static final Cell PORT_CELL = new Cell(1, 2);

  private final TemporalSchedule schedule = new TemporalSchedule(
    LocalDateTime.of(2000, 1, 1, 0, 0)
  );
  private final SimState simState = new SimState(0, schedule) {};
  private final ModelGrid modelGrid = ModelGrid.create(
    3,
    3,
    new Envelope(0, 3, 0, 3)
  );
  private final Positions<Vessel> positions = new Positions<>(
    schedule,
    modelGrid
  );
  private final Ports ports = mock(Ports.class);
  private final Port port = mock(Port.class);
  private final Fleet fleet = new Fleet(
    schedule,
    new SimpleEventManager(),
    positions,
    ports
  );
  /** What happened, in order: builds and steps, by vessel id. */
  private final List<String> events = new ArrayList<>();
  private final VesselSpecification specification = new VesselSpecification(
    SimulationScope.of(mock(Simulation.class)),
    fleet,
    schedule,
    vesselComponentFactory(scope -> {
      events.add("behaviour " + scope.getAgentLabel());
      return new RecordingTask();
    }),
    ImmutableList.of(recordedComponent("gear"), recordedComponent("hold"))
  );

  /**
   * A behaviour that records each time it starts, then runs for a second and
   * finishes.
   */
  private final class RecordingTask extends VesselTask {

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING ? Status.SUCCEEDED : recordStart();
    }

    private Status recordStart() {
      events.add("step " + getVessel().getId());
      return runFor(ofSeconds(1));
    }
  }

  private Factory<? super AgentScope<Vessel>, Object> recordedComponent(
    final String name
  ) {
    return vesselComponentFactory(scope -> {
      events.add(name + " " + scope.getAgentLabel());
      return new Object();
    });
  }

  @BeforeEach
  void setUp() {
    when(ports.portWithCode("P1")).thenReturn(Optional.of(port));
    when(port.getCode()).thenReturn("P1");
    when(port.getPoint()).thenReturn(PORT_CELL.getPoint());
    // Keeps the schedule from running out of events, which would stop it.
    schedule.scheduleRepeating(_ -> {}, 0, 1.0);
  }

  private Vessel create(final String id) {
    return specification.create(id, Optional.of("P1"), Map.of());
  }

  @Test
  void creationBuildsEachVesselsComponentsInOrderBeforeItsFirstStep() {
    create("V1");
    create("V2");

    assertThat(events).containsExactly(
      "behaviour V1",
      "gear V1",
      "hold V1",
      "behaviour V2",
      "gear V2",
      "hold V2"
    );

    schedule.stepFor(simState, ofSeconds(2));
    assertThat(events.subList(6, events.size())).contains("step V1", "step V2");
  }

  @Test
  void aNewVesselIsDockedAtItsHomePortInAStayStartingAtItsCreation() {
    final LocalDateTime creationDateTime = schedule.now();

    final Vessel vessel = create("V1");

    assertThat(vessel.getWhereabouts()).isEqualTo(
      new Docked(port, creationDateTime)
    );
  }

  @Test
  void aBuildSeesTheVesselsAttributesHomePortAndAccount() {
    final List<Vessel> vesselsBuilt = new ArrayList<>();
    final VesselSpecification specification = new VesselSpecification(
      SimulationScope.of(mock(Simulation.class)),
      fleet,
      schedule,
      new AgentLevelFactory<Vessel, RecordingTask>() {
        @Override
        protected RecordingTask newInstance(final AgentScope<Vessel> scope) {
          final Reporter<Vessel, Object, Boolean> check = (vessel, _) -> {
            assertThat(vessel.getAttributes()).containsEntry("gear", "PS");
            assertThat(vessel.getHomePort()).containsSame(port);
            assertThat(vessel.getAccount()).isNotNull();
            return vesselsBuilt.add(vessel);
          };
          contextualised(scope, globalReporter(check)).apply(null);
          return new RecordingTask();
        }
      },
      ImmutableList.of()
    );

    final Vessel vessel = specification.create(
      "V1",
      Optional.of("P1"),
      Map.of("gear", "PS")
    );

    assertThat(vesselsBuilt).containsExactly(vessel);
  }

  @Test
  void aNewVesselIsPlacedAtItsHomePort() {
    final Vessel vessel = create("V1");

    assertThat(positions.positionOf(vessel)).isEqualTo(
      modelGrid.toPoint(PORT_CELL)
    );
  }

  @Test
  void aVesselIsLabelledByItsId() {
    assertThat(create("V1")).hasToString("V1");
  }

  @Test
  void aHomePortCodeNamingNoPortGivesNoHomePortAndAnAbsentVessel() {
    when(ports.portWithCode("P9")).thenReturn(Optional.empty());

    final Vessel vessel = specification.create(
      "V1",
      Optional.of("P9"),
      Map.of()
    );

    assertThat(vessel.getHomePort()).isEmpty();
    assertThat(vessel.isPresent()).isFalse();
  }

  @Test
  void anIdTheFleetAlreadyHasIsRefused() {
    create("V1");

    assertThatThrownBy(() -> create("V1"))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1");
  }

  @Test
  void eachVesselHasItsOwnEventManager() {
    final Vessel first = create("V1");
    final Vessel second = create("V2");
    final List<String> receivedEvents = new ArrayList<>();
    first
      .getEventManager()
      .addListener(new SimpleListener<>(String.class, receivedEvents::add));

    second.getEventManager().broadcast("second");
    assertThat(receivedEvents).isEmpty();

    first.getEventManager().broadcast("first");
    assertThat(receivedEvents).containsExactly("first");
  }
}
