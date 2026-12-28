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
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.fishing.choices.Factories.numbersByCell;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselEventListener;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.HOME_PORT_CODE;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.specificationOf;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.currentPortStayStartDateTime;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.engine.SimState;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSelector;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.AttributeUpdate;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.Exit;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.HomePortUpdate;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Absent;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.AtSea;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Docked;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.fishing.vessels.holds.StandardBiomassHold;
import uk.ac.ox.poseidon.fishing.vessels.reporters.CurrentPortStayStartDateTime;
import uk.ac.ox.poseidon.fishing.vessels.tanks.SimpleFuelTank;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.positions.Positions;

class VesselWhereaboutsTest {

  private static final LocalDateTime START = LocalDateTime.of(2013, 1, 1, 0, 0);
  private static final String OTHER_PORT_CODE = "P2";
  private static final Cell PORT_CELL = new Cell(0, 0);
  private static final CatchCategory CATEGORY = new CatchCategory("C");
  private static final Species SPECIES = new Species("S", null, null);

  private final TemporalSchedule schedule = new TemporalSchedule(START);
  private final SimState simState = new SimState(0, schedule) {};
  private final ModelGrid modelGrid = ModelGrid.create(
    3,
    3,
    new Envelope(0, 3, 0, 3)
  );

  @SuppressWarnings("unchecked")
  private final Positions<Vessel> positions = mock(Positions.class);

  private final Ports ports = mock(Ports.class);
  private final Port homePort = mock(Port.class);
  private final Port otherPort = mock(Port.class);
  private final SimpleEventManager fleetEvents = new SimpleEventManager();
  private final Fleet fleet = new Fleet(
    schedule,
    fleetEvents,
    positions,
    ports
  );

  /** What fleet-level listeners hear, in order: events, and exits as "exit". */
  private final List<Object> heard = new ArrayList<>();

  /** Alternately starts a one-hour task and finishes it. */
  private static final class HourTask extends VesselTask {

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING
        ? Status.SUCCEEDED
        : runFor(ofHours(1));
    }
  }

  @BeforeEach
  void setUp() {
    schedule.scheduleRepeating(_ -> {}, 0, 1.0);
    when(ports.portWithCode(HOME_PORT_CODE)).thenReturn(Optional.of(homePort));
    when(ports.portWithCode(OTHER_PORT_CODE)).thenReturn(
      Optional.of(otherPort)
    );
    when(homePort.getCell()).thenReturn(PORT_CELL);
    when(homePort.getCell(ports)).thenReturn(PORT_CELL);
    when(positions.getModelGrid()).thenReturn(modelGrid);
    when(otherPort.getCell()).thenReturn(new Cell(1, 0));
    when(otherPort.getCell(ports)).thenReturn(new Cell(1, 0));
    fleetEvents.addListener(new SimpleListener<>(HasVessel.class, heard::add));
    fleet.addExitListener(_ -> heard.add("exit"));
  }

  /** @return a vessel created as a source creates one, then first-stepped */
  @SafeVarargs
  @SuppressWarnings("varargs")
  private Vessel createVessel(
    final Optional<String> homePortCode,
    final Map<String, ?> attributes,
    final ComponentSource<? super AgentScope<Vessel>, ?>... components
  ) {
    return createVessel(
      vesselComponentFactory(_ -> new HourTask()),
      homePortCode,
      attributes,
      components
    );
  }

  /** @return a vessel with {@code behaviour}, created as a source does */
  @SafeVarargs
  @SuppressWarnings("varargs")
  private Vessel createVessel(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour,
    final Optional<String> homePortCode,
    final Map<String, ?> attributes,
    final ComponentSource<? super AgentScope<Vessel>, ?>... components
  ) {
    final Vessel vessel = fleet.createVessel(
      "vessel",
      specificationOf(behaviour, components)
    );
    vessel.setStartingState(homePortCode, attributes, schedule.now());
    vessel.initialiseComponents();
    vessel.scheduleFirstStep();
    return vessel;
  }

  private final Simulation componentSimulation = mock(Simulation.class);

  private <T> T readComponent(
    final ComponentSource<? super AgentScope<Vessel>, ? extends T> source,
    final Vessel vessel
  ) {
    return resolve(
      source,
      AgentScope.of(SimulationScope.of(componentSimulation), vessel)
    ).get();
  }

  /** @return when {@code vessel}'s stay at port began, as its reader says */
  private static LocalDateTime portStayStartOf(final Vessel vessel) {
    return new CurrentPortStayStartDateTime().apply(vessel, null);
  }

  private Vessel createdAtHomePort() {
    return createVessel(Optional.of(HOME_PORT_CODE), Map.of());
  }

  private void step() {
    schedule.stepFor(simState, ofSeconds(1));
  }

  /** Steps an hour, past the next boundary between behaviour cycles. */
  private void stepToTheNextBoundary() {
    schedule.stepFor(simState, ofHours(1));
  }

  private static HomePortUpdate setting(final String code) {
    return new HomePortUpdate(Optional.of(code));
  }

  private static HomePortUpdate removingTheHomePort() {
    return new HomePortUpdate(Optional.empty());
  }

  @Test
  void aVesselWithAMatchingHomePortIsCreatedDockedThereSilently() {
    final Vessel vessel = createdAtHomePort();

    assertThat(vessel.getWhereabouts()).isEqualTo(new Docked(homePort, START));
    assertThat(portStayStartOf(vessel)).isEqualTo(START);
    assertThat(vessel.isDocked()).isTrue();
    assertThat(vessel.getPortDockedAt()).isSameAs(homePort);
    assertThat(vessel.isDockedAt(homePort)).isTrue();
    assertThat(vessel.isDockedAt(otherPort)).isFalse();
    assertThat(heard).isEmpty();
  }

  @Test
  void aVesselWithNoMatchingHomePortIsCreatedAbsent() {
    final Vessel vessel = createVessel(Optional.of("nowhere"), Map.of());

    assertThat(vessel.getWhereabouts()).isEqualTo(new Absent());
    assertThat(vessel.isPresent()).isFalse();
    assertThat(vessel.isDocked()).isFalse();
    assertThat(vessel.isAtSea()).isFalse();
    assertThat(vessel.isDockedAt(homePort)).isFalse();
    assertThat(heard).isEmpty();
  }

  @Test
  void anAbsentVesselCannotBeLocatedOrDockedOrUndocked() {
    final Vessel vessel = createVessel(Optional.empty(), Map.of());

    assertThatThrownBy(vessel::getCell)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("absent");
    assertThatThrownBy(vessel::getPoint).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(vessel::getCoordinate).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(() -> vessel.dockAt(homePort, START)).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(() -> vessel.undock(START)).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(vessel::getPortDockedAt).isInstanceOf(
      IllegalStateException.class
    );
  }

  @Test
  void undockingAndDockingMoveBetweenDockedAndAtSeaWithoutTouchingPositions() {
    final Vessel vessel = createdAtHomePort();
    when(positions.positionOf(vessel)).thenReturn(modelGrid.toPoint(PORT_CELL));

    vessel.undock(START);
    assertThat(vessel.getWhereabouts()).isEqualTo(new AtSea());
    assertThat(vessel.isDockedAt(homePort)).isFalse();
    assertThatThrownBy(vessel::getPortDockedAt).isInstanceOf(
      IllegalStateException.class
    );

    vessel.dockAt(homePort, START.plusHours(3));
    assertThat(vessel.getWhereabouts()).isEqualTo(
      new Docked(homePort, START.plusHours(3))
    );
    assertThat(portStayStartOf(vessel)).isEqualTo(START.plusHours(3));
    verify(positions, never()).remove(vessel);
    verify(positions, times(1)).add(vessel, modelGrid.toPoint(PORT_CELL));
  }

  @Test
  void aHomePortMovingOutAndBackIsAnnouncedWithItsDateAndPort() {
    final Vessel vessel = createdAtHomePort();

    vessel.queue(removingTheHomePort());
    stepToTheNextBoundary();
    assertThat(vessel.isPresent()).isFalse();
    verify(positions).remove(vessel);

    vessel.queue(setting(HOME_PORT_CODE));
    stepToTheNextBoundary();
    assertThat(vessel.getWhereabouts()).isEqualTo(
      new Docked(homePort, START.plusHours(1))
    );
    assertThat(portStayStartOf(vessel)).isEqualTo(START.plusHours(1));
    assertThat(vessel.isPresent()).isTrue();
    verify(positions, times(2)).add(vessel, modelGrid.toPoint(PORT_CELL));

    assertThat(heard).containsExactly(
      new BecameAbsentEvent(vessel, homePort, START),
      new BecamePresentEvent(vessel, homePort, START.plusHours(1))
    );
  }

  @Test
  void aMoveBetweenModelledHomePortsLeavesTheVesselWhereItIsAndSilent() {
    final Vessel vessel = createdAtHomePort();

    vessel.queue(setting(OTHER_PORT_CODE));
    stepToTheNextBoundary();

    assertThat(vessel.getHomePort()).containsSame(otherPort);
    assertThat(vessel.getWhereabouts()).isEqualTo(new Docked(homePort, START));
    assertThat(heard).isEmpty();
    verify(positions, never()).remove(vessel);
  }

  @Test
  void statementsAppliedTogetherGiveOneNetEventOrNone() {
    final Vessel vessel = createdAtHomePort();

    vessel.queue(removingTheHomePort());
    vessel.queue(setting(OTHER_PORT_CODE));
    stepToTheNextBoundary();
    assertThat(heard).isEmpty();
    assertThat(vessel.getWhereabouts()).isEqualTo(new Docked(homePort, START));

    vessel.queue(setting("nowhere"));
    vessel.queue(removingTheHomePort());
    stepToTheNextBoundary();
    assertThat(heard).hasSize(1).first().isInstanceOf(BecameAbsentEvent.class);
  }

  @Test
  void aVesselAtSeaCannotBecomeAbsent() {
    final Vessel vessel = createdAtHomePort();
    vessel.undock(START);

    vessel.queue(removingTheHomePort());

    assertThatThrownBy(this::stepToTheNextBoundary)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("at sea");
  }

  @Test
  void anAtSeaQueueMovingItsHomePortOutAndBackChecksOnlyTheNetResult() {
    final Vessel vessel = createdAtHomePort();
    vessel.undock(START);
    heard.clear();

    vessel.queue(removingTheHomePort());
    vessel.queue(setting(OTHER_PORT_CODE));
    stepToTheNextBoundary();

    assertThat(vessel.getWhereabouts()).isEqualTo(new AtSea());
    assertThat(vessel.getHomePort()).containsSame(otherPort);
    assertThat(heard).isEmpty();
    verify(positions, never()).remove(vessel);
    verify(positions, never()).add(vessel, modelGrid.toPoint(new Cell(1, 0)));
  }

  private static Factory<
    ? super AgentScope<Vessel>,
    SimpleListener<HasVessel>
  > recordingEventsIn(final List<HasVessel> events) {
    return vesselEventListener(
      vesselComponentFactory(_ ->
        new SimpleListener<>(HasVessel.class, events::add)
      )
    );
  }

  @Test
  void anUpdateEqualToTheCurrentStateRebuildsNothing() {
    final List<Object> builtComponents = new ArrayList<>();
    final Factory<? super AgentScope<Vessel>, Object> build =
      vesselComponentFactory(_ -> builtComponents.add(new Object()));
    final Vessel vessel = createVessel(
      Optional.of(HOME_PORT_CODE),
      Map.of("generation", "old"),
      selectedBy("generation", entry("old", build), entry("new", build))
    );
    assertThat(builtComponents).hasSize(1);

    vessel.queue(setting(HOME_PORT_CODE));
    vessel.queue(
      new AttributeUpdate(
        ImmutableMap.of("generation", "old"),
        ImmutableSet.of()
      )
    );
    stepToTheNextBoundary();

    assertThat(builtComponents).hasSize(1);
    assertThat(vessel.getHomePort()).containsSame(homePort);
  }

  /**
   * @return a vessel created at {@code homePortCode}, with a component varying
   *         by generation, recording in {@code oldEvents} and
   *         {@code newEvents} what each generation's build hears, then given
   *         the home port {@code newHomePortCode} and the new generation
   */
  private Vessel movedFromTo(
    final String homePortCode,
    final String newHomePortCode,
    final List<HasVessel> oldEvents,
    final List<HasVessel> newEvents
  ) {
    final Vessel vessel = createVessel(
      Optional.of(homePortCode),
      Map.of("generation", "old"),
      selectedBy(
        "generation",
        entry("old", recordingEventsIn(oldEvents)),
        entry("new", recordingEventsIn(newEvents))
      )
    );
    vessel.queue(setting(newHomePortCode));
    vessel.queue(
      new AttributeUpdate(
        ImmutableMap.of("generation", "new"),
        ImmutableSet.of()
      )
    );
    stepToTheNextBoundary();
    return vessel;
  }

  @Test
  void bothSelectionsHearTheVesselBecomePresent() {
    final List<HasVessel> oldEvents = new ArrayList<>();
    final List<HasVessel> newEvents = new ArrayList<>();

    final Vessel vessel = movedFromTo(
      "nowhere",
      HOME_PORT_CODE,
      oldEvents,
      newEvents
    );

    final var event = new BecamePresentEvent(vessel, homePort, START);
    assertThat(oldEvents).containsExactly(event);
    assertThat(newEvents).containsExactly(event);
  }

  // The old generation has no reader: its entry is never read.
  @Test
  void aReaderChosenAfterAChangeOfAttributesDatesAStayFromCreation() {
    final Factory<
      ? super AgentScope<Vessel>,
      Reporter<Vessel, Object, LocalDateTime>
    > neverRead = vesselComponentFactory(_ -> (_, _) -> {
      throw new AssertionError("The old generation was read");
    });
    final ComponentSource<
      ? super AgentScope<Vessel>,
      Reporter<Vessel, Object, LocalDateTime>
    > reader = selectedBy(
      "generation",
      entry("old", neverRead),
      entry("new", currentPortStayStartDateTime())
    );
    final Vessel vessel = createVessel(
      Optional.of(HOME_PORT_CODE),
      Map.of("generation", "old"),
      reader
    );
    stepToTheNextBoundary();

    vessel.queue(
      new AttributeUpdate(
        ImmutableMap.of("generation", "new"),
        ImmutableSet.of()
      )
    );
    stepToTheNextBoundary();

    assertThat(readComponent(reader, vessel).apply(vessel, null)).isEqualTo(
      START
    );
  }

  @Test
  void bothSelectionsHearTheVesselBecomeAbsent() {
    final List<HasVessel> oldEvents = new ArrayList<>();
    final List<HasVessel> newEvents = new ArrayList<>();

    final Vessel vessel = movedFromTo(
      HOME_PORT_CODE,
      "nowhere",
      oldEvents,
      newEvents
    );

    final var event = new BecameAbsentEvent(vessel, homePort, START);
    assertThat(oldEvents).containsExactly(event);
    assertThat(newEvents).containsExactly(event);
  }

  @Test
  void noComponentHearsItsVesselsExit() {
    final List<HasVessel> events = new ArrayList<>();
    final Vessel vessel = createVessel(
      Optional.of(HOME_PORT_CODE),
      Map.of(),
      recordingEventsIn(events)
    );

    vessel.queue(new Exit());
    stepToTheNextBoundary();

    assertThat(events).isEmpty();
    assertThat(heard).containsExactly(
      new BecameAbsentEvent(vessel, homePort, START),
      "exit"
    );
  }

  /** @return a behaviour listed for the gears PS and OTB only */
  private static ComponentSelector<
    Vessel,
    Task<Vessel>
  > behaviourForPsAndOtb() {
    final Factory<? super AgentScope<Vessel>, Task<Vessel>> hourTask =
      vesselComponentFactory(_ -> new HourTask());
    return selectedBy("gear", entry("PS", hourTask), entry("OTB", hourTask));
  }

  /** @return a component recording in {@code log} its builds and its ends */
  private static Factory<? super AgentScope<Vessel>, Object> recordingBuildsIn(
    final List<String> log
  ) {
    return vesselComponentFactory(scope -> {
      log.add("build");
      scope.addTeardown(_ -> log.add("end"));
      return new Object();
    });
  }

  private static AttributeUpdate settingGear(final String gear) {
    return new AttributeUpdate(
      ImmutableMap.of("gear", gear),
      ImmutableSet.of()
    );
  }

  /**
   * @return a behaviour listed for the gears PS and OTB, recording in
   *         {@code log} the builds and ends of each gear's behaviour
   */
  private static ComponentSelector<
    Vessel,
    Task<Vessel>
  > behaviourForPsAndOtbRecordingIn(final List<String> log) {
    return selectedBy(
      "gear",
      entry("PS", behaviourRecordingBuildsIn(log, "PS")),
      entry("OTB", behaviourRecordingBuildsIn(log, "OTB"))
    );
  }

  private static Factory<
    ? super AgentScope<Vessel>,
    Task<Vessel>
  > behaviourRecordingBuildsIn(final List<String> log, final String gear) {
    return vesselComponentFactory(scope -> {
      log.add("build behaviour " + gear);
      scope.addTeardown(_ -> log.add("end behaviour " + gear));
      return new HourTask();
    });
  }

  @Test
  void aVesselWhoseBehaviourIsNotListedIsCreatedAbsentWithItsOtherComponents() {
    final List<String> log = new ArrayList<>();
    final Vessel vessel = createVessel(
      behaviourForPsAndOtb(),
      Optional.of(HOME_PORT_CODE),
      Map.of("gear", "GNS"),
      recordingBuildsIn(log)
    );

    assertThat(vessel.getWhereabouts()).isEqualTo(new Absent());
    assertThat(vessel.isPresent()).isFalse();
    assertThat(log).containsExactly("build");
    assertThat(heard).isEmpty();
  }

  @Test
  void aVesselWithNoMatchingHomePortIsCreatedWithItsBehaviourAndComponents() {
    final List<String> log = new ArrayList<>();
    final Vessel vessel = createVessel(
      behaviourForPsAndOtbRecordingIn(log),
      Optional.of("nowhere"),
      Map.of("gear", "PS"),
      recordingBuildsIn(log)
    );

    assertThat(vessel.isPresent()).isFalse();
    assertThat(log).containsExactly("build behaviour PS", "build");
    assertThat(heard).isEmpty();
  }

  @Test
  void aDockedVesselWhoseBehaviourStopsResolvingKeepsItsOtherComponentsAndBecomesAbsent() {
    final List<String> log = new ArrayList<>();
    final Vessel vessel = createVessel(
      behaviourForPsAndOtbRecordingIn(log),
      Optional.of(HOME_PORT_CODE),
      Map.of("gear", "PS"),
      recordingBuildsIn(log)
    );

    vessel.queue(settingGear("GNS"));
    stepToTheNextBoundary();

    assertThat(vessel.getWhereabouts()).isEqualTo(new Absent());
    assertThat(vessel.isPresent()).isFalse();
    assertThat(log).containsExactly("build behaviour PS", "build");
    assertThat(heard).containsExactly(
      new BecameAbsentEvent(vessel, homePort, START)
    );
    verify(positions).remove(vessel);
  }

  @Test
  void anAbsentVesselWhoseBehaviourResolvesAgainBuildsOnlyItsBehaviourAndDocks() {
    final List<String> log = new ArrayList<>();
    final Vessel vessel = createVessel(
      behaviourForPsAndOtbRecordingIn(log),
      Optional.of(HOME_PORT_CODE),
      Map.of("gear", "GNS"),
      recordingBuildsIn(log)
    );

    vessel.queue(settingGear("PS"));
    stepToTheNextBoundary();

    assertThat(vessel.getWhereabouts()).isEqualTo(new Docked(homePort, START));
    assertThat(vessel.isPresent()).isTrue();
    assertThat(log).containsExactly("build", "build behaviour PS");
    assertThat(heard).containsExactly(
      new BecamePresentEvent(vessel, homePort, START)
    );
  }

  @Test
  void anAttributeUpdateWhileAbsentReselectsTheBehaviour() {
    final List<String> log = new ArrayList<>();
    final Vessel vessel = createVessel(
      behaviourForPsAndOtbRecordingIn(log),
      Optional.of("nowhere"),
      Map.of("gear", "PS"),
      selectedBy(
        "gear",
        entry("PS", recordingBuildsIn(log)),
        entry("OTB", recordingBuildsIn(log))
      )
    );

    vessel.queue(settingGear("OTB"));
    step();

    assertThat(vessel.getWhereabouts()).isEqualTo(new Absent());
    assertThat(log).containsExactly(
      "build behaviour PS",
      "build",
      "build behaviour OTB",
      "build"
    );
    assertThat(heard).isEmpty();
  }

  @Test
  void becomingPresentBuildsNothingAndStartsTheBehaviourStepping() {
    final List<String> log = new ArrayList<>();
    final List<LocalDateTime> runs = new ArrayList<>();
    final Factory<? super AgentScope<Vessel>, Task<Vessel>> behaviour =
      vesselComponentFactory(_ ->
        new VesselTask() {
          @Override
          public Status execute() {
            runs.add(schedule.now());
            return getStatus() == Status.RUNNING
              ? Status.SUCCEEDED
              : runFor(ofHours(1));
          }
        }
      );
    final Vessel vessel = createVessel(
      behaviour,
      Optional.of("nowhere"),
      Map.of(),
      recordingBuildsIn(log)
    );
    stepToTheNextBoundary();
    assertThat(runs).isEmpty();

    vessel.queue(setting(HOME_PORT_CODE));
    step();

    assertThat(vessel.isPresent()).isTrue();
    assertThat(log).containsExactly("build");
    assertThat(runs).containsExactly(START.plusHours(1));
  }

  @Test
  void aVesselKeepsItsMemoryHoldAndTankAcrossAbsence() {
    final var memory = numbersByCell();
    final Factory<? super AgentScope<Vessel>, Hold> hold =
      vesselComponentFactory(_ ->
        new StandardBiomassHold(
          () -> bucket -> new CategorisedCatch(Map.of(CATEGORY, bucket)),
          10.0
        )
      );
    final Factory<? super AgentScope<Vessel>, SimpleFuelTank> tank =
      vesselComponentFactory(_ -> new SimpleFuelTank(100, 100));
    final Vessel vessel = createVessel(
      Optional.of(HOME_PORT_CODE),
      Map.of(),
      memory,
      hold,
      tank
    );
    readComponent(memory, vessel)
      .forPartitionOf(vessel)
      .record(PORT_CELL, 1.0, START, (_, observation, _) -> observation);
    readComponent(hold, vessel).addContent(
      new CategorisedCatch(Map.of(CATEGORY, Bucket.of(SPECIES, 6.0)))
    );
    readComponent(tank, vessel).consumeFuel(40);

    vessel.queue(removingTheHomePort());
    stepToTheNextBoundary();
    assertThat(vessel.isPresent()).isFalse();
    vessel.queue(setting(HOME_PORT_CODE));
    stepToTheNextBoundary();

    assertThat(vessel.isPresent()).isTrue();
    final Map<Cell, Double> rememberedValues = new HashMap<>();
    readComponent(memory, vessel)
      .forCurrentPartition()
      .forEachEntry(rememberedValues::put);
    assertThat(rememberedValues).containsExactly(entry(PORT_CELL, 1.0));
    assertThat(
      readComponent(hold, vessel).getContent().getTotalBiomassInKg()
    ).isEqualTo(6.0);
    assertThat(readComponent(tank, vessel).getCurrentFuelInLitres()).isEqualTo(
      60
    );
  }

  @Test
  void anUnmatchedComponentFailsOnlyWhenReadAfterTheVesselBecomesPresent() {
    final var selector = selectedBy(
      "gear",
      entry("PS", recordingBuildsIn(new ArrayList<>()))
    );
    final Vessel vessel = createVessel(
      Optional.of("nowhere"),
      Map.of("gear", "OTB"),
      selector
    );
    assertThat(vessel.isPresent()).isFalse();

    vessel.queue(setting(HOME_PORT_CODE));
    step();

    assertThat(vessel.isPresent()).isTrue();
    assertThatThrownBy(() -> readComponent(selector, vessel))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("gear")
      .hasMessageContaining("OTB");
  }

  @Test
  void anExitFromDockedAnnouncesBecomingAbsentBeforeTheFleetsExit() {
    final Vessel vessel = createdAtHomePort();
    final List<Vessel> absentWhileStillInFleet = new ArrayList<>();
    fleetEvents.addListener(
      new SimpleListener<>(BecameAbsentEvent.class, event -> {
        assertThat(event.getVessel()).isSameAs(vessel);
        assertThat(vessel.isPresent()).isFalse();
        verify(positions).remove(vessel);
        assertThat(fleet.getVessel(vessel.getId())).contains(vessel);
        absentWhileStillInFleet.add(vessel);
      })
    );

    vessel.queue(new Exit());
    stepToTheNextBoundary();

    assertThat(heard).containsExactly(
      new BecameAbsentEvent(vessel, homePort, START),
      "exit"
    );
    assertThat(vessel.isPresent()).isFalse();
    assertThat(absentWhileStillInFleet).containsExactly(vessel);
    assertThat(fleet.getVessel(vessel.getId())).isEmpty();
    verify(positions).remove(vessel);
  }

  @Test
  void anExitAtSeaIsAnError() {
    final Vessel vessel = createdAtHomePort();
    vessel.undock(START);
    heard.clear();

    vessel.queue(new Exit());

    assertThatThrownBy(this::stepToTheNextBoundary)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("cannot exit at sea");
    assertThat(heard).isEmpty();
  }

  @Test
  void anExitWhileAbsentAnnouncesNothingButTheFleetsExit() {
    final Vessel vessel = createVessel(Optional.empty(), Map.of());

    vessel.queue(new Exit());
    step();

    assertThat(heard).containsExactly("exit");
  }

  @Test
  void aVesselExitingAfterItsHomePortMovedOutAnnouncesOnceFromWhereItStarted() {
    final Vessel vessel = createdAtHomePort();

    vessel.queue(removingTheHomePort());
    vessel.queue(new Exit());
    stepToTheNextBoundary();

    assertThat(heard).containsExactly(
      new BecameAbsentEvent(vessel, homePort, START),
      "exit"
    );
  }
}
