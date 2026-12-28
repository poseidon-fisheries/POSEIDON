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
import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.HOME_PORT_CODE;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.newVessel;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.branch.Sequence;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sim.engine.SimState;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.market.Sale;
import uk.ac.ox.poseidon.fishing.regulations.actions.DepartureAction;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.regulations.actions.InstantFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.tasks.general.WaitFor;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.AttributeUpdate;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.HomePortUpdate;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.positions.Positions;

class VesselTest {

  private static final LocalDateTime START = LocalDateTime.of(2013, 1, 1, 0, 0);

  private final TemporalSchedule schedule = new TemporalSchedule(START);
  private final SimState simState = new SimState(0, schedule) {};
  private final RecordingTask behaviour = new RecordingTask();
  private final Vessel vessel = vesselWithItsBehaviour(behaviour);

  /**
   * A behaviour that records when it is stepped. Each behaviour cycle starts
   * a task of {@link #taskDuration} on one step and finishes it on the next.
   */
  private final class RecordingTask extends VesselTask {

    private final List<LocalDateTime> stepDateTimes = new ArrayList<>();
    private final List<Vessel> vesselsRead = new ArrayList<>();
    private Duration taskDuration = ofSeconds(1);

    @Override
    public Status execute() {
      stepDateTimes.add(schedule.now());
      vesselsRead.add(getVessel());
      return getStatus() == Status.RUNNING
        ? Status.SUCCEEDED
        : runFor(taskDuration);
    }
  }

  /**
   * @return a vessel on {@link #schedule} with a home port and {@code
   *         behaviour} built, whose first step is not yet scheduled
   */
  private Vessel vesselWithItsBehaviour(final Task<Vessel> behaviour) {
    final Factory<? super AgentScope<Vessel>, Task<Vessel>> behaviourComponent =
      vesselComponentFactory(scope -> behaviour);
    final Vessel vessel = vesselWithAHomePort(behaviourComponent);
    vessel.initialiseComponents();
    return vessel;
  }

  /**
   * @return a vessel on {@link #schedule} with a home port, which steps the
   *         behaviour {@code behaviour} builds, with no component built
   */
  private Vessel vesselWithAHomePort(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour
  ) {
    final Ports ports = mock(Ports.class);
    when(ports.portWithCode("P1")).thenReturn(Optional.of(mock(Port.class)));
    final Vessel vessel = newVessel(
      schedule,
      SpecificationFixtures.mockPositions(),
      ports,
      behaviour
    );
    vessel.setStartingState(Optional.of("P1"), Map.of(), START);
    return vessel;
  }

  /**
   * Keeps the schedule from running out of events, which would stop it.
   */
  @BeforeEach
  void setUp() {
    schedule.scheduleRepeating(_ -> {}, 0, 1.0);
  }

  private static AttributeUpdate setting(
    final String attribute,
    final Object value
  ) {
    return new AttributeUpdate(
      ImmutableMap.of(attribute, value),
      ImmutableSet.of()
    );
  }

  private static AttributeUpdate removing(final String attribute) {
    return new AttributeUpdate(ImmutableMap.of(), ImmutableSet.of(attribute));
  }

  private void stepFor(final Duration duration) {
    schedule.stepFor(simState, duration);
  }

  @Test
  void aVesselWithItsBehaviourAndAHomePortIsPresent() {
    assertThat(vessel.isPresent()).isTrue();
  }

  @Test
  void aVesselWithoutAHomePortIsAbsent() {
    vessel.setStartingState(Optional.empty(), Map.of(), START);
    assertThat(vessel.isPresent()).isFalse();
  }

  @Test
  void aVesselIsNotSteppedBeforeItsFirstStepIsScheduled() {
    stepFor(ofSeconds(3));
    assertThat(behaviour.stepDateTimes).isEmpty();
  }

  @Test
  void theBehaviourReachesItsVesselOnlyDuringAStep() {
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(1));
    assertThat(behaviour.vesselsRead).containsExactly(vessel);
    assertThatThrownBy(behaviour::getVessel)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("read its vessel outside a step");
  }

  @Test
  void aBehaviourRestartsWithAPositiveDurationTaskInTheStepItFinishes() {
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(3));
    assertThat(behaviour.stepDateTimes).containsExactly(
      START,
      START.plusSeconds(1),
      START.plusSeconds(1),
      START.plusSeconds(2),
      START.plusSeconds(2)
    );
  }

  @Test
  void aBehaviourThatFinishesWithoutAnyTaskTakingTimeFails() {
    final class FinishesAtOnceTask extends VesselTask {

      @Override
      public Status execute() {
        return Status.SUCCEEDED;
      }
    }
    final Vessel finishingVessel = vesselWithItsBehaviour(
      new FinishesAtOnceTask()
    );
    finishingVessel.scheduleFirstStep();

    assertThatThrownBy(() -> schedule.step(simState))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(finishingVessel.getId())
      .hasMessageContaining(START.toString())
      .hasMessageContaining("finished without any task taking time");
  }

  @Test
  void aBehaviourThatOnlyWaitsForZeroDurationFails() {
    final Vessel waitingVessel = vesselWithItsBehaviour(
      new WaitFor((_, _) -> Duration.ZERO)
    );
    waitingVessel.scheduleFirstStep();

    assertThatThrownBy(() -> schedule.step(simState))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(waitingVessel.getId())
      .hasMessageContaining(START.toString())
      .hasMessageContaining("finished without any task taking time");
  }

  @Test
  void aZeroDurationWaitCompletesAndTheNextTaskStartsInTheSameStep() {
    final WaitFor wait = new WaitFor((_, _) -> Duration.ZERO);
    final Sequence<Vessel> sequence = new Sequence<>();
    sequence.addChild(wait);
    sequence.addChild(behaviour);
    vesselWithItsBehaviour(sequence).scheduleFirstStep();

    schedule.step(simState);

    assertThat(wait.getStatus()).isEqualTo(Task.Status.SUCCEEDED);
    assertThat(behaviour.stepDateTimes).containsExactly(START);
  }

  @Test
  void aNegativeDurationWaitIsRejected() {
    vesselWithItsBehaviour(
      new WaitFor((_, _) -> ofSeconds(-1))
    ).scheduleFirstStep();

    assertThatThrownBy(() -> schedule.step(simState))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("task duration must be positive");
  }

  @ParameterizedTest
  @ValueSource(longs = { 0, -1 })
  void aVesselRejectsANonPositiveTaskDuration(final long seconds) {
    final Duration duration = ofSeconds(seconds);

    assertThatThrownBy(() -> vessel.setTaskDuration(duration))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("task duration must be positive");
  }

  @Test
  void aStatementOnAVesselWithNoStepPendingSchedulesOneAtOnce() {
    vessel.setStartingState(Optional.empty(), Map.of(), START);
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(2));
    vessel.queue(new HomePortUpdate(Optional.of("P1")));
    assertThat(vessel.getHomePort()).isEmpty();
    stepFor(ofSeconds(2));
    assertThat(behaviour.stepDateTimes).containsExactly(
      START.plusSeconds(2),
      START.plusSeconds(3),
      START.plusSeconds(3)
    );
  }

  @Test
  void aStatementOnAVesselWithAStepPendingKeepsASingleStepChain() {
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(2));
    vessel.queue(setting("gear", "PS"));
    vessel.queue(setting("gear", "OTB"));
    stepFor(ofSeconds(2));
    assertThat(behaviour.stepDateTimes).containsExactly(
      START,
      START.plusSeconds(1),
      START.plusSeconds(1),
      START.plusSeconds(2),
      START.plusSeconds(2),
      START.plusSeconds(3),
      START.plusSeconds(3)
    );
    assertThat(vessel.getAttributes()).containsEntry("gear", "OTB");
  }

  @Test
  void aVesselThatLosesItsHomePortStopsUntilAStatementGivesItOneBack() {
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(2));
    vessel.queue(new HomePortUpdate(Optional.empty()));
    stepFor(ofSeconds(3));
    vessel.queue(new HomePortUpdate(Optional.of("P1")));
    stepFor(ofSeconds(2));
    // The task running when the home port goes is finished at 2 seconds
    assertThat(behaviour.stepDateTimes).containsExactly(
      START,
      START.plusSeconds(1),
      START.plusSeconds(1),
      START.plusSeconds(2),
      START.plusSeconds(5),
      START.plusSeconds(6),
      START.plusSeconds(6)
    );
  }

  @Test
  void aStatementMadeDuringTheVesselsOwnStepIsAppliedWhenItsTaskFinishes() {
    final class StatesItsGearTask extends VesselTask {

      @Override
      public Status execute() {
        return getStatus() == Status.RUNNING ? Status.SUCCEEDED : stateGear();
      }

      private Status stateGear() {
        getVessel().queue(setting("gear", "PS"));
        return runFor(ofSeconds(1));
      }
    }
    final Vessel vessel = vesselWithItsBehaviour(new StatesItsGearTask());
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(1));
    assertThat(vessel.getAttributes()).doesNotContainKey("gear");
    stepFor(ofSeconds(1));
    assertThat(vessel.getAttributes()).containsEntry("gear", "PS");
  }

  @Test
  void aRunningBehaviourIsSteppedAgainAfterItsTaskDuration() {
    behaviour.taskDuration = ofHours(1);
    vessel.scheduleFirstStep();
    stepFor(ofHours(2));
    assertThat(behaviour.stepDateTimes).containsExactly(
      START,
      START.plusHours(1),
      START.plusHours(1)
    );
  }

  @Test
  void aBehaviourThatKeepsRunningWithoutSettingANewTaskDurationFails() {
    final class KeepsRunningTask extends VesselTask {

      @Override
      public Status execute() {
        return getStatus() == Status.RUNNING
          ? Status.RUNNING
          : runFor(ofHours(1));
      }
    }
    vesselWithItsBehaviour(new KeepsRunningTask()).scheduleFirstStep();
    stepFor(ofSeconds(1));
    assertThatThrownBy(() -> stepFor(ofHours(2)))
      .isInstanceOf(NullPointerException.class)
      .hasMessageContaining("no task set a duration this step");
  }

  @Test
  void twoTasksCannotSetADurationInOneStep() {
    final class SetsTwoDurationsTask extends VesselTask {

      @Override
      public Status execute() {
        getVessel().setTaskDuration(ofHours(1));
        return runFor(ofHours(2));
      }
    }
    vesselWithItsBehaviour(new SetsTwoDurationsTask()).scheduleFirstStep();
    assertThatThrownBy(() -> stepFor(ofSeconds(1)))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("task duration was already set this step");
  }

  @Test
  void aBehaviourThatFinishesWithATaskDurationSetFails() {
    final class FinishesWithADurationTask extends VesselTask {

      @Override
      public Status execute() {
        getVessel().setTaskDuration(ofHours(1));
        return Status.SUCCEEDED;
      }
    }
    vesselWithItsBehaviour(new FinishesWithADurationTask()).scheduleFirstStep();
    assertThatThrownBy(() -> stepFor(ofSeconds(1)))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("not running, but a task set a duration");
  }

  @Test
  void aStatementWaitsUntilTheBehaviourFinishesItsTask() {
    behaviour.taskDuration = ofHours(1);
    vessel.scheduleFirstStep();
    stepFor(ofSeconds(1));
    vessel.queue(setting("gear", "PS"));
    // Up to just before the step at one hour, in which the task finishes
    stepFor(ofHours(1).minusSeconds(1));
    assertThat(vessel.getAttributes()).doesNotContainKey("gear");
    stepFor(ofSeconds(1));
    assertThat(vessel.getAttributes()).containsEntry("gear", "PS");
  }

  /** The cell {@link #vesselDockedAt} places its vessel and port on. */
  private static final Cell PORT_CELL = new Cell(0, 0);

  /**
   * @return a vessel whose home port is {@code port}, docked there on
   *         {@link #PORT_CELL}, on no trip
   */
  private static Vessel vesselDockedAt(final Port port) {
    @SuppressWarnings("unchecked")
    final Positions<Vessel> positions = mock(
      Positions.class,
      RETURNS_DEEP_STUBS
    );
    final Ports ports = mock(Ports.class);
    final Vessel vessel = newVessel(
      mock(TemporalSchedule.class),
      positions,
      ports,
      vesselComponentFactory(_ -> mock(VesselTask.class))
    );
    final ModelGrid modelGrid = ModelGrid.create(
      3,
      3,
      new Envelope(0, 3, 0, 3)
    );
    when(positions.getModelGrid()).thenReturn(modelGrid);
    when(positions.positionOf(vessel)).thenReturn(PORT_CELL.getPoint());
    when(ports.portWithCode(HOME_PORT_CODE)).thenReturn(Optional.of(port));
    when(port.getCode()).thenReturn(HOME_PORT_CODE);
    when(port.getPoint()).thenReturn(PORT_CELL.getPoint());
    vessel.setStartingState(Optional.of(HOME_PORT_CODE), Map.of(), START);
    return vessel;
  }

  @Test
  void aVesselStartsDockedAtItsHomePort() {
    final Port homePort = mock(Port.class);
    final Ports ports = mock(Ports.class);
    when(ports.portWithCode("P1")).thenReturn(Optional.of(homePort));
    when(homePort.getCode()).thenReturn("P1");
    when(homePort.getPoint()).thenReturn(PORT_CELL.getPoint());
    final Vessel vessel = newVessel(
      schedule,
      SpecificationFixtures.mockPositions(),
      ports,
      vesselComponentFactory(_ -> behaviour)
    );

    vessel.setStartingState(Optional.of("P1"), Map.of(), START);

    assertThat(vessel.getPortDockedAt()).isSameAs(homePort);
  }

  @Test
  void aVesselDocksOnlyAtThePortsPoint() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    vessel.undock(START);
    final Port elsewhere = mock(Port.class);
    when(elsewhere.getCode()).thenReturn("P2");
    when(elsewhere.getPoint()).thenReturn(new Cell(1, 0).getPoint());
    when(vessel.getPorts().portWithCode("P2")).thenReturn(
      Optional.of(elsewhere)
    );

    assertThatThrownBy(() -> vessel.dockAt(elsewhere, START))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("not the port's point");
    assertThat(vessel.isDocked()).isFalse();
  }

  @Test
  void aDockedVesselHasNoCell() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);

    assertThatThrownBy(vessel::getCell)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("docked");
  }

  @Test
  void aDockedVesselCannotDockAgain() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);

    assertThatThrownBy(() -> vessel.dockAt(port, START))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("cannot dock at");
  }

  @Test
  void aVesselAtSeaCannotUndock() {
    final Vessel vessel = vesselDockedAt(mock(Port.class));
    vessel.undock(START);

    assertThatThrownBy(() -> vessel.undock(START))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("not docked");
  }

  @Test
  void dockingAndUndockingAreBroadcastOnTheVesselsEventManager() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    final List<Object> events = new ArrayList<>();
    vessel
      .getEventManager()
      .addListener(new SimpleListener<>(DockingEvent.class, events::add));
    vessel
      .getEventManager()
      .addListener(new SimpleListener<>(UndockingEvent.class, events::add));

    vessel.undock(START.plusHours(1));
    vessel.dockAt(port, START.plusHours(2));

    assertThat(events).containsExactly(
      new UndockingEvent(vessel, port, START.plusHours(1)),
      new DockingEvent(vessel, port, START.plusHours(2))
    );
  }

  @Test
  void startingATripUndocksTheVesselFromTheTripsOrigin() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);

    startTrip(vessel);

    assertThat(vessel.isDocked()).isFalse();
    assertThat(vessel.getCurrentTrip().getOrigin()).isSameAs(port);
  }

  @Test
  void aVesselAtSeaCannotStartATrip() {
    final Vessel vessel = vesselDockedAt(mock(Port.class));
    vessel.undock(START);

    assertThatThrownBy(() -> startTrip(vessel))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("cannot start a trip at sea");
  }

  @Test
  void aDockingDuringATripReachesTheTripsListeners() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    startTrip(vessel);
    final List<DockingEvent> events = new ArrayList<>();
    vessel
      .getCurrentTrip()
      .getEventManager()
      .addListener(new SimpleListener<>(DockingEvent.class, events::add));

    vessel.dockAt(port, START.plusHours(8));

    assertThat(events).containsExactly(
      new DockingEvent(vessel, port, START.plusHours(8))
    );
  }

  @Test
  void aStopDuringATripBecomesOneOfItsPortCalls() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    startTrip(vessel);

    vessel.dockAt(port, START.plusHours(3));
    vessel.undock(START.plusHours(4));

    assertThat(vessel.getCurrentTrip().getPortCalls()).containsExactly(
      new PortCall(port, START.plusHours(3), START.plusHours(4))
    );
  }

  @Test
  void endTripEndsTheCurrentTrip() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    startTrip(vessel);
    final Trip trip = vessel.getCurrentTrip();
    vessel.dockAt(port, START.plusHours(8));

    vessel.endTrip(trip, START.plusHours(9), List.of());

    assertThat(vessel.getCurrentTrip()).isNull();
    assertThat(trip.getEndDateTime()).isEqualTo(START.plusHours(9));
  }

  @Test
  void endTripRefusesATripThatIsNotTheCurrentTrip() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);
    startTrip(vessel);
    vessel.dockAt(port, START.plusHours(8));

    assertThatThrownBy(() ->
      vessel.endTrip(mock(Trip.class), START.plusHours(9), List.of())
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("not its current trip");
    assertThat(vessel.getCurrentTrip()).isNotNull();
  }

  @Test
  void startTripStartsTheTripGivenForTheOriginWithItsKind() {
    final Port port = mock(Port.class);
    final Vessel vessel = vesselDockedAt(port);

    vessel.startTrip(origin ->
      new FishingTrip(vessel, origin, new Cell(1, 0), START)
    );

    assertThat(vessel.getCurrentTrip()).isInstanceOf(FishingTrip.class);
    assertThat(vessel.getCurrentTrip().getOrigin()).isSameAs(port);
  }

  @Test
  void aVesselCannotStartTheTripOfAnother() {
    final Vessel vessel = vesselDockedAt(mock(Port.class));
    final Vessel otherVessel = vesselDockedAt(mock(Port.class));

    assertThatThrownBy(() ->
      vessel.startTrip(origin ->
        new Trip(otherVessel, origin, new Cell(1, 0), START)
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("cannot start the trip of");
    assertThat(vessel.getCurrentTrip()).isNull();
    assertThat(vessel.isDocked()).isTrue();
  }

  @Test
  void aDepartureIsAtTheDockedVesselsPosition() {
    final ModelGrid grid = ModelGrid.create(2, 2, new Envelope(10, 12, 40, 42));
    final Positions<Vessel> positions = new Positions<>(schedule, grid);
    final Ports ports = mock(Ports.class);
    final Port port = mock(Port.class);
    when(ports.portWithCode(HOME_PORT_CODE)).thenReturn(Optional.of(port));
    final Cell portCell = new Cell(1, 0);
    final Double2D portPoint = new Double2D(1, 0.25);
    when(port.getCode()).thenReturn(HOME_PORT_CODE);
    when(port.getPoint()).thenReturn(portPoint);
    final Vessel vessel = newVessel(
      schedule,
      positions,
      ports,
      vesselComponentFactory(_ -> behaviour)
    );
    vessel.setStartingState(Optional.of(HOME_PORT_CODE), Map.of(), START);
    assertThat(vessel.isDocked()).isTrue();

    final var departure = new DepartureAction(vessel, START, mock(Gear.class));

    assertThat(departure.getModelGrid()).isSameAs(grid);
    assertThat(departure.getStartPoint()).isEqualTo(portPoint);
    assertThat(departure.getEndPoint()).isEqualTo(portPoint);
    assertThat(departure.getStartCoordinate()).isEqualTo(
      new Coordinate(11, 41.75)
    );
    assertThat(departure.getEndCoordinate()).isEqualTo(
      departure.getStartCoordinate()
    );
    vessel.undock(START);
    assertThat(vessel.getCell()).isEqualTo(portCell);
    assertThat(
      departure.getModelGrid().toCell(departure.getStartPoint())
    ).isEqualTo(vessel.getCell());
  }

  @Test
  void aDepartureDoesNotNeedTheDockedVesselsCell() {
    final ModelGrid grid = ModelGrid.create(2, 1, new Envelope(10, 12, 40, 41));
    final Vessel vessel = mock(Vessel.class, RETURNS_DEEP_STUBS);
    final var point = new Double2D(1, 0.5);
    when(vessel.getPoint()).thenReturn(point);
    when(vessel.getAttributes()).thenReturn(Map.of());
    when(vessel.getCell()).thenThrow(new IllegalStateException());
    when(vessel.getVesselPositions().getModelGrid()).thenReturn(grid);
    when(vessel.getHomePort()).thenReturn(Optional.of(mock(Port.class)));

    final var departure = new DepartureAction(vessel, START, mock(Gear.class));

    assertThat(departure.getStartPoint()).isEqualTo(point);
  }

  @Test
  void aRecordKeepsTheAttributesAndHomePortTheVesselHadWhenItWasMade() {
    final Port firstPort = mock(Port.class);
    final Port secondPort = mock(Port.class);
    final Ports ports = mock(Ports.class);
    when(ports.portWithCode("P1")).thenReturn(Optional.of(firstPort));
    when(ports.portWithCode("P2")).thenReturn(Optional.of(secondPort));
    final Vessel vessel = newVessel(
      schedule,
      SpecificationFixtures.mockPositions(),
      ports,
      vesselComponentFactory(_ -> behaviour)
    );
    vessel.setStartingState(Optional.of("P1"), Map.of("gear", "PS"), START);
    vessel.initialiseComponents();
    final ExtendedFishingAction fishing = new ExtendedFishingAction(
      vessel,
      START,
      ofHours(1),
      new Double2D(0.5, 0.5),
      mock(Gear.class)
    );
    final InstantFishingAction instant = new InstantFishingAction(
      vessel,
      START,
      new Double2D(0.5, 0.5),
      mock(Gear.class)
    );
    final Sale sale = new Sale(START, "sale", null, vessel, List.of(), null);
    final FishingActionEvent event = new FishingActionEvent(fishing, null);

    vessel.queue(new HomePortUpdate(Optional.of("P2")));
    vessel.queue(setting("gear", "OTB"));
    stepFor(ofSeconds(1));

    assertThat(fishing.getAttributes()).containsExactly(entry("gear", "PS"));
    assertThat(sale.getAttributes()).containsExactly(entry("gear", "PS"));
    assertThat(vessel.getAttributes()).containsExactly(entry("gear", "OTB"));
    assertThat(fishing.getHomePort()).isSameAs(firstPort);
    assertThat(instant.getHomePort()).isSameAs(firstPort);
    assertThat(sale.getHomePort()).isSameAs(firstPort);
    assertThat(event.getHomePort()).isSameAs(firstPort);
    assertThat(vessel.getHomePort()).containsSame(secondPort);
  }

  @Test
  void aRecordOfAVesselWithoutAModelledHomePortFailsNamingTheVessel() {
    final Vessel vessel = vesselWithAHomePort(
      vesselComponentFactory(_ -> behaviour)
    );
    when(vessel.getVesselPositions().getModelGrid()).thenReturn(
      ModelGrid.create(1, 1, new Envelope(0, 1, 0, 1))
    );
    vessel.setStartingState(Optional.empty(), Map.of(), START);

    assertThatThrownBy(() ->
      new ExtendedFishingAction(
        vessel,
        START,
        ofHours(1),
        new Double2D(0.5, 0.5),
        mock(Gear.class)
      )
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(vessel.getId());
    assertThatThrownBy(() ->
      new InstantFishingAction(
        vessel,
        START,
        new Double2D(0.5, 0.5),
        mock(Gear.class)
      )
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(vessel.getId());
    assertThatThrownBy(() ->
      new Sale(START, "sale", null, vessel, List.of(), null)
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(vessel.getId());
  }

  @Test
  void aVesselReportsItsPointAsACoordinateAndItsHomePortsCell() {
    @SuppressWarnings("unchecked")
    final Positions<Vessel> positions = mock(
      Positions.class,
      RETURNS_DEEP_STUBS
    );
    final Port homePort = mock(Port.class);
    final Ports ports = mock(Ports.class);
    when(ports.portWithCode("P1")).thenReturn(Optional.of(homePort));
    when(homePort.getCode()).thenReturn("P1");
    when(homePort.getPoint()).thenReturn(PORT_CELL.getPoint());
    final Vessel vessel = newVessel(
      schedule,
      positions,
      ports,
      vesselComponentFactory(_ -> behaviour)
    );
    vessel.setStartingState(Optional.of("P1"), Map.of(), START);
    final Double2D point = new Double2D(1, 2);
    final Coordinate coordinate = new Coordinate(3.5, 40.5);
    when(positions.positionOf(vessel)).thenReturn(point);
    when(positions.getModelGrid().toCoordinate(point)).thenReturn(coordinate);

    assertThat(vessel.getCoordinate()).isEqualTo(coordinate);
    assertThat(vessel.getHomePort()).containsSame(homePort);
  }

  /** Starts a plain trip for {@code vessel}, at {@link #START}. */
  private static void startTrip(final Vessel vessel) {
    vessel.startTrip(origin -> new Trip(vessel, origin, new Cell(1, 0), START));
  }
}
