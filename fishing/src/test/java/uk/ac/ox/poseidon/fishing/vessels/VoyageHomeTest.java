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

import static java.time.Duration.ofHours;
import static java.time.Duration.ofMinutes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.tasks.branches.Factories.fallbackTask;
import static uk.ac.ox.poseidon.fishing.tasks.branches.Factories.sequenceTask;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.behaviour;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.engine.SimState;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.HomePortUpdate;
import uk.ac.ox.poseidon.fishing.vessels.reporters.HomePort;
import uk.ac.ox.poseidon.fishing.vessels.reporters.VesselIsDockedAt;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

/**
 * A home port changed while a vessel travels home, on a behaviour of NW Med's
 * shape: at its home port, the vessel departs on a trip; elsewhere, it travels
 * home, in a run of its own.
 */
class VoyageHomeTest {

  private final TemporalSchedule schedule = new TemporalSchedule(
    LocalDateTime.of(2000, 1, 1, 0, 0)
  );
  private final SimState simState = new SimState(0, schedule) {};
  private final VesselField vesselField = mock(VesselField.class);
  private final PortGrid portGrid = mock(PortGrid.class);
  private final Map<Vessel, Cell> cells = new HashMap<>();
  private final Fleet fleet = new Fleet(
    schedule,
    new SimpleEventManager(),
    vesselField,
    portGrid
  );
  /** What the vessel did, in order. */
  private final List<String> log = new ArrayList<>();
  private final VesselSpecification specification = new VesselSpecification(
    SimulationScope.of(mock(Simulation.class)),
    fleet,
    schedule,
    behaviour(
      fallbackTask(
        sequenceTask(
          vesselComponentFactory(scope -> new IsDockedAtHomePort()),
          vesselComponentFactory(scope -> new Departure())
        ),
        vesselComponentFactory(scope -> new VoyageHome())
      )
    ),
    ImmutableMap.of()
  );

  private static final class IsDockedAtHomePort extends VesselTask {

    private final VesselIsDockedAt dockedAtHomePort = new VesselIsDockedAt(
      new HomePort()
    );

    @Override
    public Status execute() {
      return dockedAtHomePort.apply(getVessel(), null)
        ? Status.SUCCEEDED
        : Status.FAILED;
    }
  }

  /** Departs on a trip of an hour. */
  private final class Departure extends VesselTask {

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING ? Status.SUCCEEDED : depart();
    }

    private Status depart() {
      log.add(
        "depart from " + getVessel().getHomePort().orElseThrow().getCode()
      );
      return runFor(ofHours(1));
    }
  }

  /**
   * Undocks and travels three hours to the home port it has as it sets off,
   * where it docks.
   */
  private final class VoyageHome extends VesselTask {

    private Port destination;

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING ? arrive() : setOff();
    }

    private Status setOff() {
      destination = getVessel().getHomePort().orElseThrow();
      getVessel().undock(schedule.now());
      log.add("travel home to " + destination.getCode());
      return runFor(ofHours(3));
    }

    private Status arrive() {
      getVessel().setCurrentCell(portGrid.getCell(destination));
      getVessel().dockAt(destination, schedule.now());
      log.add("arrive at " + destination.getCode());
      return Status.SUCCEEDED;
    }
  }

  @BeforeEach
  void setUp() {
    port("P1", new Cell(1, 1));
    port("P2", new Cell(2, 2));
    port("P3", new Cell(3, 3));
    when(vesselField.setCell(any(), any())).thenAnswer(invocation -> {
      cells.put(invocation.getArgument(0), invocation.getArgument(1));
      return true;
    });
    when(vesselField.getCell(any())).thenAnswer(invocation ->
      cells.get(invocation.<Vessel>getArgument(0))
    );
    // Keeps the schedule from running out of events, which would stop it.
    schedule.scheduleRepeating(_ -> {}, 0, 1.0);
  }

  private void port(final String code, final Cell cell) {
    final Port port = mock(Port.class);
    when(port.getCode()).thenReturn(code);
    when(portGrid.getObject(code)).thenReturn(Optional.of(port));
    when(portGrid.getCell(port)).thenReturn(cell);
  }

  private void stepFor(final Duration duration) {
    schedule.stepFor(simState, duration);
  }

  private void changeHomePort(final String code) {
    fleet.queue("V1", new HomePortUpdate(Optional.of(code)));
  }

  @Test
  void aHomePortChangedDuringAVoyageHomeTakesEffectOnArrivalBeforeTheNextDeparture() {
    specification.create("V1", Optional.of("P1"), Map.of());
    stepFor(ofMinutes(30));
    changeHomePort("P2");
    stepFor(ofMinutes(90));
    changeHomePort("P3");
    stepFor(ofHours(6));

    assertThat(log).containsExactly(
      "depart from P1",
      "travel home to P2",
      "arrive at P2",
      "travel home to P3",
      "arrive at P3",
      "depart from P3"
    );
  }
}
