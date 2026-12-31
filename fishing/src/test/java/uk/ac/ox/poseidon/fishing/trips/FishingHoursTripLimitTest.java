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

package uk.ac.ox.poseidon.fishing.trips;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.Factories.combinedDuration;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dateTimeAfter;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.duration;
import static uk.ac.ox.poseidon.core.time.Factories.time;
import static uk.ac.ox.poseidon.core.time.windows.Factories.dailyTimeWindow;
import static uk.ac.ox.poseidon.core.time.windows.Factories.durationUntilTimeWindowOpens;
import static uk.ac.ox.poseidon.fishing.travel.Factories.travelTimeHomeFromCell;
import static uk.ac.ox.poseidon.fishing.travel.Factories.travelTimeToCell;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.build;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.componentGiving;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * The time a trip to a candidate cell would take, as a scenario composes it
 * from travel times, the wait for fishing hours and the set: a vessel at its
 * home port, a candidate two hours away and a set of an hour, with fishing
 * hours from 20:00 to 06:00.
 */
class FishingHoursTripLimitTest {

  private static final Double2D PORT_POINT = new Double2D(1.0, 0.5);
  private static final Cell CANDIDATE = new Cell(2, 0);

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope scope = SimulationScope.of(simulation);
  private final Port homePort = testPort("P1", PORT_POINT);
  private final Vessel vessel = mock(Vessel.class);
  private final Factory<? super AgentScope<Vessel>, Engine> engine =
    componentGiving(vessel, engineGoing10Kph());
  private final Factory<Scope, RouteFinder> routeFinder = globally(
    stubRouteFinder()
  );

  private static Engine engineGoing10Kph() {
    final Engine engine = mock(Engine.class);
    when(engine.getCruisingSpeedInKph()).thenReturn(10.0);
    return engine;
  }

  private static RouteFinder stubRouteFinder() {
    final RouteFinder finder = mock(RouteFinder.class);
    final ModelGrid grid = ModelGrid.create(3, 1, new Envelope(10, 13, 40, 41));
    when(finder.getModelGrid()).thenReturn(grid);
    when(finder.findRoute(PORT_POINT, CANDIDATE.getPoint())).thenReturn(
      Optional.of(
        new Route(List.of(PORT_POINT, CANDIDATE.getPoint()), List.of(20.0))
      )
    );
    when(finder.findRoute(CANDIDATE.getPoint(), PORT_POINT)).thenReturn(
      Optional.of(
        new Route(List.of(CANDIDATE.getPoint(), PORT_POINT), List.of(20.0))
      )
    );
    return finder;
  }

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getPoint()).thenReturn(PORT_POINT);
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    build(vessel, engine);
  }

  private void clockAt(final int hour) {
    when(simulation.getTemporalSchedule()).thenReturn(
      new TemporalSchedule(LocalDateTime.of(2000, 1, 1, hour, 0))
    );
  }

  /** Travel out, wait from the arrival for the hours, set, travel home. */
  private Duration tripDurationWithFishingHours() {
    final var travelTimeToCell = travelTimeToCell(engine, routeFinder);
    return resolve(
      combinedDuration(
        travelTimeToCell,
        durationUntilTimeWindowOpens(
          dateTimeAfter(now(), travelTimeToCell),
          dailyTimeWindow(time(20, 0, 0), time(6, 0, 0))
        ),
        constant(duration(0, 1, 0, 0)),
        travelTimeHomeFromCell(engine, routeFinder)
      ),
      AgentScope.of(scope, vessel)
    )
      .get()
      .apply(vessel, CANDIDATE);
  }

  @Test
  void theWaitIsCountedFromTheArrivalNotTheDeparture() {
    // Leaves at 05:00 and arrives at 07:00, so it waits thirteen hours for
    // 20:00, not eleven
    clockAt(5);

    assertThat(tripDurationWithFishingHours()).isEqualTo(Duration.ofHours(18));
  }

  @Test
  void aVesselArrivingInsideTheWindowDoesNotWait() {
    clockAt(18);

    assertThat(tripDurationWithFishingHours()).isEqualTo(Duration.ofHours(5));
  }

  @Test
  void aFleetFishingAroundTheClockHasNoWaitTerm() {
    clockAt(5);

    assertThat(
      resolve(
        combinedDuration(
          travelTimeToCell(engine, routeFinder),
          constant(duration(0, 1, 0, 0)),
          travelTimeHomeFromCell(engine, routeFinder)
        ),
        AgentScope.of(scope, vessel)
      )
        .get()
        .apply(vessel, CANDIDATE)
    ).isEqualTo(Duration.ofHours(5));
  }
}
