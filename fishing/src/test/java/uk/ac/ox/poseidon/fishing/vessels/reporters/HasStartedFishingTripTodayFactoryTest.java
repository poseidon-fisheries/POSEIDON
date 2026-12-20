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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.trips.TripStartEvent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class HasStartedFishingTripTodayFactoryTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 19, 0);

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);
  private final EventManager vesselEventManager = new SimpleEventManager();
  private final HasStartedFishingTripTodayFactory factory =
    new HasStartedFishingTripTodayFactory();
  private Reporter<Object, Object, Boolean> hasStartedFishingTripToday;

  @BeforeEach
  void buildForTheVessel() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    final TemporalSchedule schedule = mock(TemporalSchedule.class);
    when(schedule.now()).thenAnswer(_ -> NOW);
    when(simulation.getTemporalSchedule()).thenReturn(schedule);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getEventManager()).thenReturn(vesselEventManager);
    hasStartedFishingTripToday = resolve(factory, componentScope()).get();
  }

  private AgentScope<Vessel> componentScope() {
    return AgentScope.of(SimulationScope.of(simulation), vessel);
  }

  @Test
  void eachVesselAnswersForItsOwnTrips() {
    final Vessel otherVessel = mock(Vessel.class);
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getEventManager()).thenReturn(new SimpleEventManager());
    final Reporter<
      Object,
      Object,
      Boolean
    > otherVesselHasStartedFishingTripToday = resolve(
      factory,
      AgentScope.of(SimulationScope.of(simulation), otherVessel)
    ).get();

    vesselEventManager.broadcast(
      new FishingTripStartEvent(vessel, mock(Port.class), NOW.withHour(7))
    );

    assertThat(hasStartedFishingTripToday.apply(vessel, null)).isTrue();
    assertThat(
      otherVesselHasStartedFishingTripToday.apply(otherVessel, null)
    ).isFalse();
    // Bound to its own vessel, it answers for that vessel whatever context
    // it is asked with.
    assertThat(
      otherVesselHasStartedFishingTripToday.apply(vessel, null)
    ).isFalse();
  }

  @Test
  void hearsTheFishingTripsStartedOnTheVesselsEventManager() {
    vesselEventManager.broadcast(
      new FishingTripStartEvent(vessel, mock(Port.class), NOW.withHour(7))
    );

    assertThat(hasStartedFishingTripToday.apply(vessel, null)).isTrue();
  }

  @Test
  void aComponentBuiltLaterReadsTheSameRecord() {
    vesselEventManager.broadcast(
      new FishingTripStartEvent(vessel, mock(Port.class), NOW.withHour(7))
    );

    assertThat(
      resolve(factory, componentScope()).get().apply(vessel, null)
    ).isTrue();
  }

  @Test
  void doesNotHearTripsOfOtherKinds() {
    vesselEventManager.broadcast(
      new TripStartEvent(vessel, mock(Port.class), NOW.withHour(7))
    );

    assertThat(hasStartedFishingTripToday.apply(vessel, null)).isFalse();
  }
}
