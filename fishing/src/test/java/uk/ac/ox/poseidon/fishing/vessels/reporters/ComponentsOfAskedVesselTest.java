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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.Factories.other;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.regulations.actions.Factories.departureNow;
import static uk.ac.ox.poseidon.fishing.regulations.predicates.Factories.fishingAtCellIsPermitted;
import static uk.ac.ox.poseidon.fishing.travel.Factories.travelTimeHomeFromCell;
import static uk.ac.ox.poseidon.fishing.travel.Factories.travelTimeToCell;
import static uk.ac.ox.poseidon.fishing.trips.Factories.lastFishingTripStart;
import static uk.ac.ox.poseidon.fishing.trips.Factories.plannedDepartureDateTime;
import static uk.ac.ox.poseidon.fishing.trips.Factories.plannedInitialDestination;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.componentGiving;
import static uk.ac.ox.poseidon.fishing.vessels.gears.Factories.expectedFishingEventDuration;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.componentProperty;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.hasStartedFishingTripToday;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.vesselHoldIsFilledTo;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;
import static uk.ac.ox.poseidon.regulations.predicates.Factories.isPermitted;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.regulations.actions.DepartureAction;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.trips.BasicTripPlan;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.trips.LastFishingTripStartFactory;
import uk.ac.ox.poseidon.fishing.trips.TripPlan;
import uk.ac.ox.poseidon.fishing.trips.TripPlanner;
import uk.ac.ox.poseidon.fishing.trips.TripStartEvent;
import uk.ac.ox.poseidon.fishing.vessels.GivenComponents.GivenComponent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.regulations.Regulations;

/**
 * Reporters that read a component of a vessel look at the vessel they are asked
 * about. Each reporter here is built once, for the simulation, and the two
 * vessels' answers differ.
 */
class ComponentsOfAskedVesselTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 7, 0);
  private static final Duration LONG_TOW = Duration.ofHours(5);
  private static final Duration SHORT_TOW = Duration.ofHours(1);
  private static final Cell CELL = new Cell(1, 0);
  private static final Cell OTHER_CELL = new Cell(2, 0);

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope scope = SimulationScope.of(simulation);
  private final Vessel vessel = vessel("V1", "OTB");
  private final Vessel otherVessel = vessel("V2", "PS");
  private final GivenComponent<Gear> gear = componentGiving(
    vessel,
    gearExpecting(LONG_TOW)
  );

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getTemporalSchedule()).thenReturn(
      new TemporalSchedule(NOW)
    );
    gear.giveTo(otherVessel, gearExpecting(SHORT_TOW));
  }

  @Test
  void expectedFishingEventDurationReadsTheAskedVesselsGear() {
    buildForBoth(gear);

    assertAnswers(expectedFishingEventDuration(gear), LONG_TOW, SHORT_TOW);
  }

  @Test
  void componentPropertyReadsTheAskedVesselsComponent() {
    buildForBoth(gear);

    assertAnswers(
      componentProperty(gear, "expectedFishingEventDuration"),
      LONG_TOW,
      SHORT_TOW
    );
  }

  @Test
  void aDepartureNowIsJudgedWithTheAskedVesselsGear() {
    buildForBoth(gear);
    final Regulations<DepartureAction> onlyShortTows = action ->
      action.getGear().getExpectedFishingEventDuration().equals(SHORT_TOW);

    assertAnswers(
      isPermitted(departureNow(gear), globally(onlyShortTows)),
      false,
      true
    );
  }

  @Test
  void fishingAtACellIsJudgedWithTheAskedVesselsGear() {
    buildForBoth(gear);
    final Regulations<ExtendedFishingAction> onlyShortTows = action ->
      action.getGear().getExpectedFishingEventDuration().equals(SHORT_TOW);
    final var reporter = resolve(
      fishingAtCellIsPermitted(gear, globally(onlyShortTows), now()),
      scope
    ).get();

    assertThat(reporter.apply(vessel, CELL)).isFalse();
    assertThat(reporter.apply(otherVessel, CELL)).isTrue();
  }

  @Test
  void travelTimesReadTheAskedVesselsEngine() {
    final GivenComponent<Engine> engine = componentGiving(
      vessel,
      engineGoing(10.0)
    );
    engine.giveTo(otherVessel, engineGoing(20.0));
    buildForBoth(engine);
    final RouteFinder routeFinder = mock(RouteFinder.class);
    when(routeFinder.findRoute(any(), any())).thenAnswer(invocation ->
      Optional.of(
        new Route(
          List.of(invocation.getArgument(0), invocation.getArgument(1)),
          List.of(20.0)
        )
      )
    );

    final var timeToCell = resolve(
      travelTimeToCell(engine, globally(routeFinder)),
      scope
    ).get();
    final var timeHome = resolve(
      travelTimeHomeFromCell(engine, globally(routeFinder)),
      scope
    ).get();

    assertThat(timeToCell.apply(vessel, CELL)).isEqualTo(Duration.ofHours(2));
    assertThat(timeToCell.apply(otherVessel, CELL)).isEqualTo(
      Duration.ofHours(1)
    );
    assertThat(timeHome.apply(vessel, CELL)).isEqualTo(Duration.ofHours(2));
    assertThat(timeHome.apply(otherVessel, CELL)).isEqualTo(
      Duration.ofHours(1)
    );
  }

  @Test
  void thePlannedTripIsTheAskedVessels() {
    final GivenComponent<TripPlanner<TripPlan<Cell>>> tripPlanner =
      componentGiving(vessel, plannerHolding(CELL, NOW));
    tripPlanner.giveTo(
      otherVessel,
      plannerHolding(OTHER_CELL, NOW.plusHours(1))
    );
    buildForBoth(tripPlanner);

    assertAnswers(plannedInitialDestination(tripPlanner), CELL, OTHER_CELL);
    assertAnswers(plannedDepartureDateTime(tripPlanner), NOW, NOW.plusHours(1));
  }

  @Test
  void aHoldIsFilledIfTheAskedVesselsIs() {
    final GivenComponent<Hold> hold = componentGiving(vessel, hold(true));
    hold.giveTo(otherVessel, hold(false));
    buildForBoth(hold);

    assertAnswers(vesselHoldIsFilledTo(hold, 0.9), true, false);
  }

  @Test
  void aTripHasStartedTodayIfTheAskedVesselStartedIt() {
    final LastFishingTripStartFactory lastFishingTripStart =
      lastFishingTripStart();
    buildForBoth(lastFishingTripStart);
    vessel
      .getEventManager()
      .broadcast(new FishingTripStartEvent(vessel, testPort("P1"), NOW));

    assertAnswers(
      hasStartedFishingTripToday(lastFishingTripStart),
      true,
      false
    );
  }

  @Test
  void aTripThatIsNotAFishingTripDoesNotCount() {
    final LastFishingTripStartFactory lastFishingTripStart =
      lastFishingTripStart();
    buildForBoth(lastFishingTripStart);
    vessel
      .getEventManager()
      .broadcast(new TripStartEvent(vessel, testPort("P1"), NOW));

    assertAnswers(
      hasStartedFishingTripToday(lastFishingTripStart),
      false,
      false
    );
  }

  @Test
  void aVesselWithoutTheRecordOfItsTripsStopsTheRun() {
    final LastFishingTripStartFactory lastFishingTripStart =
      lastFishingTripStart();
    final var reporter = resolve(
      hasStartedFishingTripToday(lastFishingTripStart),
      scope
    ).get();

    assertThatThrownBy(() -> reporter.apply(vessel, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("LastFishingTripStartFactory")
      .hasMessageContaining("additional components");
  }

  @Test
  void aSelectedGearIsTheAskedVesselsAndFollowsItsAttribute() {
    final var selectedGear = selectedBy(
      "gear",
      entry("OTB", gearFactory(LONG_TOW)),
      entry("PS", gearFactory(SHORT_TOW))
    );
    buildForBoth(selectedGear);
    final var expectedDuration = expectedFishingEventDuration(selectedGear);
    assertAnswers(expectedDuration, LONG_TOW, SHORT_TOW);

    when(otherVessel.getAttributes()).thenReturn(Map.of("gear", "OTB"));
    // The selection has not followed the attribute yet
    assertAnswers(expectedDuration, LONG_TOW, SHORT_TOW);

    AgentScope.of(scope, otherVessel).reselectComponents();

    assertAnswers(expectedDuration, LONG_TOW, LONG_TOW);
  }

  private <R> void assertAnswers(
    final ReporterFactory<? super Vessel, Object, ? extends R> factory,
    final R answer,
    final R otherAnswer
  ) {
    final var reporter = resolve(factory, scope).get();
    final var reporterOfOther = resolve(other(factory), scope).get();

    assertThat(reporter.apply(vessel, null)).isEqualTo(answer);
    assertThat(reporter.apply(otherVessel, null)).isEqualTo(otherAnswer);
    assertThat(reporterOfOther.apply(vessel, otherVessel)).isEqualTo(
      otherAnswer
    );
  }

  private void buildForBoth(
    final ComponentSource<? super AgentScope<Vessel>, ?> source
  ) {
    resolve(source, AgentScope.of(scope, vessel));
    resolve(source, AgentScope.of(scope, otherVessel));
  }

  private GivenComponent<Gear> gearFactory(final Duration expectedDuration) {
    final GivenComponent<Gear> factory = componentGiving(
      vessel,
      gearExpecting(expectedDuration)
    );
    factory.giveTo(otherVessel, gearExpecting(expectedDuration));
    return factory;
  }

  private static Vessel vessel(final String id, final String gearCode) {
    @SuppressWarnings("unchecked")
    final Positions<Vessel> positions = mock(Positions.class);
    when(positions.getModelGrid()).thenReturn(
      ModelGrid.create(3, 1, new Envelope(10, 13, 40, 41))
    );
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getLabel()).thenReturn(id);
    when(vessel.getAttributes()).thenReturn(Map.of("gear", gearCode));
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getEventManager()).thenReturn(new SimpleEventManager());
    when(vessel.getVesselPositions()).thenReturn(positions);
    when(vessel.getCell()).thenReturn(new Cell(0, 0));
    when(vessel.getPoint()).thenReturn(new Double2D(0.5, 0.5));
    final Port homePort = testPort(id, new Double2D(0.5, 0.5));
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    return vessel;
  }

  private static Gear gearExpecting(final Duration duration) {
    final Gear gear = mock(Gear.class);
    when(gear.getExpectedFishingEventDuration()).thenReturn(duration);
    return gear;
  }

  private static Engine engineGoing(final double speedInKph) {
    final Engine engine = mock(Engine.class);
    when(engine.getCruisingSpeedInKph()).thenReturn(speedInKph);
    return engine;
  }

  private static Hold hold(final boolean filled) {
    final Hold hold = mock(Hold.class);
    when(hold.isFilledTo(anyDouble())).thenReturn(filled);
    return hold;
  }

  private static TripPlanner<TripPlan<Cell>> plannerHolding(
    final Cell initialDestination,
    final LocalDateTime departureDateTime
  ) {
    return new TripPlanner<>() {
      @Override
      public void planTrip() {}

      @Override
      public Optional<TripPlan<Cell>> getPlan() {
        return Optional.of(
          new BasicTripPlan<>(initialDestination, departureDateTime)
        );
      }
    };
  }
}
