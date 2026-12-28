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

package uk.ac.ox.poseidon.fishing.tasks.travel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.tasks.travel.TravelTasks.*;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task.Status;
import com.badlogic.gdx.ai.btree.branch.Sequence;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.reporters.CurrentTripDestination;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

class TravelToTest {

  private final TravelTasks travelTasks = new TravelTasks();

  @Test
  void setsOffAlongTheRouteAndMovesPositionsUntilArrival() throws Exception {
    final AtomicReference<LocalDateTime> now = new AtomicReference<>(NOW);
    final Positions<Vessel> positions = new Positions<>(now::get, MODEL_GRID);
    final Vessel vessel = vesselCruisingAtTenKph(positions);
    final Double2D waypoint = new Double2D(1.0, 0.5);
    final Route route = new Route(
      List.of(ORIGIN.getPoint(), waypoint, DESTINATION.getPoint()),
      List.of(2.5, 2.5)
    );
    final RouteFinder routeFinder = stubRouteFinder(
      ORIGIN.getPoint(),
      DESTINATION.getPoint(),
      route
    );
    final List<TravelEvent> events = new ArrayList<>();
    final EventManager eventManager = new SimpleEventManager();
    eventManager.addListener(
      new SimpleListener<>(TravelEvent.class, events::add)
    );
    final TravelTo task = new TravelTo(
      (_, _) -> DESTINATION,
      travelTasks::engine,
      travelTasks::fuelTank,
      routeFinder,
      (_, _) -> eventManager,
      now::get
    );
    setTaskObject(task, vessel);

    final Status departureStatus = task.execute();

    assertThat(departureStatus).isEqualTo(Status.RUNNING);
    verify(vessel).setTaskDuration(Duration.ofMinutes(30));
    verify(travelTasks.fuelTank(), never()).consumeFuel(any(Double.class));
    assertThat(events).isEmpty();

    now.set(NOW.plusMinutes(15));
    assertThat(positions.positionOf(vessel)).isEqualTo(waypoint);
    assertThat(positions.directionInRadiansOf(vessel)).contains(0.0);

    now.set(NOW.plusMinutes(30));
    final Status arrivalStatus = task.execute();

    assertThat(arrivalStatus).isEqualTo(Status.SUCCEEDED);
    verify(travelTasks.fuelTank()).consumeFuel(15.0);
    assertThat(positions.positionOf(vessel)).isEqualTo(DESTINATION.getPoint());
    assertThat(positions.directionInRadiansOf(vessel)).isEmpty();
    assertThat(events).containsExactly(
      new TravelEvent(vessel, TimedRoute.atSpeed(route, NOW, 10.0))
    );
    assertThat(events.getFirst().getStartDateTime()).isEqualTo(NOW);
    assertThat(events.getFirst().getEndDateTime()).isEqualTo(
      NOW.plusMinutes(30)
    );
  }

  @Test
  void succeedsAtOnceWithoutFuelOrEventWhenAlreadyAtDestination()
    throws Exception {
    final Positions<Vessel> positions = new Positions<>(() -> NOW, MODEL_GRID);
    final Vessel vessel = vesselCruisingAtTenKph(positions);
    final RouteFinder routeFinder = mock(RouteFinder.class);
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    final EventManager eventManager = mock(EventManager.class);
    final TravelTo task = new TravelTo(
      (_, _) -> ORIGIN,
      travelTasks::engine,
      travelTasks::fuelTank,
      routeFinder,
      (_, _) -> eventManager,
      () -> NOW
    );
    setTaskObject(task, vessel);

    final Status status = task.execute();

    assertThat(status).isEqualTo(Status.SUCCEEDED);
    verify(routeFinder, never()).findRoute(any(), any());
    verify(vessel, never()).setTaskDuration(any());
    verify(travelTasks.fuelTank(), never()).consumeFuel(any(Double.class));
    verify(eventManager, never()).broadcast(any());
  }

  @Test
  void failsNamingBothPlacesInDegreesWhenLandSeparatesThem() throws Exception {
    final Vessel vessel = vesselCruisingAtTenKph();
    final RouteFinder routeFinder = mock(RouteFinder.class);
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(
      routeFinder.findRoute(ORIGIN.getPoint(), DESTINATION.getPoint())
    ).thenReturn(Optional.empty());
    final TravelTo task = new TravelTo(
      (_, _) -> DESTINATION,
      travelTasks::engine,
      travelTasks::fuelTank,
      routeFinder,
      (_, _) -> mock(EventManager.class),
      () -> NOW
    );
    setTaskObject(task, vessel);

    assertThatThrownBy(task::execute)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(
        MODEL_GRID.toCoordinate(ORIGIN.getPoint()).toString()
      )
      .hasMessageContaining(
        MODEL_GRID.toCoordinate(DESTINATION.getPoint()).toString()
      )
      .hasMessageContaining("land separates them");
  }

  @Test
  void travelsOutAndBackAsOneTaskInTwoPlacesOfATree() {
    final AtomicReference<LocalDateTime> now = new AtomicReference<>(NOW);
    final Positions<Vessel> positions = new Positions<>(now::get, MODEL_GRID);
    final Vessel vessel = vesselCruisingAtTenKph(positions);
    final AtomicReference<Destination> destination = new AtomicReference<>(
      DESTINATION
    );
    final Trip trip = vessel.getCurrentTrip();
    when(trip.getDestination()).thenAnswer(_ -> destination.get());
    doAnswer(_ -> {
      destination.set(ORIGIN);
      return null;
    })
      .when(trip)
      .setDestinationToTripOrigin();
    final Route outbound = new Route(
      List.of(ORIGIN.getPoint(), DESTINATION.getPoint()),
      List.of(5.0)
    );
    final Route inbound = new Route(
      List.of(DESTINATION.getPoint(), ORIGIN.getPoint()),
      List.of(5.0)
    );
    final RouteFinder routeFinder = mock(RouteFinder.class);
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(
      routeFinder.findRoute(ORIGIN.getPoint(), DESTINATION.getPoint())
    ).thenReturn(Optional.of(outbound));
    when(
      routeFinder.findRoute(DESTINATION.getPoint(), ORIGIN.getPoint())
    ).thenReturn(Optional.of(inbound));
    final List<TravelEvent> travelEvents = new ArrayList<>();
    final EventManager eventManager = new SimpleEventManager();
    eventManager.addListener(
      new SimpleListener<>(TravelEvent.class, travelEvents::add)
    );
    final TravelTo travel = new TravelTo(
      new CurrentTripDestination(),
      travelTasks::engine,
      travelTasks::fuelTank,
      routeFinder,
      (_, _) -> eventManager,
      now::get
    );
    @SuppressWarnings("unchecked")
    final BehaviorTree<Vessel> tree = new BehaviorTree<>(
      new Sequence<>(travel, new SetDestinationToOrigin(), travel)
    );
    final AtomicReference<Duration> nextDelay = new AtomicReference<>();
    doAnswer(invocation -> {
      nextDelay.set(invocation.getArgument(0));
      return null;
    })
      .when(vessel)
      .setTaskDuration(any());

    do {
      tree.setObject(vessel);
      tree.step();
      tree.setObject(null);
      if (tree.getStatus() == Status.RUNNING) {
        now.set(now.get().plus(nextDelay.get()));
      }
    } while (tree.getStatus() == Status.RUNNING);

    assertThat(travelEvents).containsExactly(
      new TravelEvent(vessel, TimedRoute.atSpeed(outbound, NOW, 10.0)),
      new TravelEvent(
        vessel,
        TimedRoute.atSpeed(inbound, NOW.plusMinutes(30), 10.0)
      )
    );
    assertThat(positions.positionOf(vessel)).isEqualTo(ORIGIN.getPoint());
    assertThatThrownBy(travel::getVessel)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("read its vessel outside a step");
  }

  @Test
  void resettingClearsTheActiveRoute() throws Exception {
    final Vessel vessel = vesselCruisingAtTenKph();
    final Route route = new Route(
      List.of(ORIGIN.getPoint(), DESTINATION.getPoint()),
      List.of(5.0)
    );
    final TravelTo task = new TravelTo(
      (_, _) -> DESTINATION,
      travelTasks::engine,
      travelTasks::fuelTank,
      stubRouteFinder(ORIGIN.getPoint(), DESTINATION.getPoint(), route),
      (_, _) -> mock(EventManager.class),
      () -> NOW
    );
    setTaskObject(task, vessel);
    task.execute();

    task.resetTask();

    assertThatThrownBy(task::getObject).isInstanceOf(
      IllegalStateException.class
    );
  }

  private static RouteFinder stubRouteFinder(
    final Double2D startPoint,
    final Double2D endPoint,
    final Route route
  ) {
    final RouteFinder routeFinder = mock(RouteFinder.class);
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(routeFinder.findRoute(startPoint, endPoint)).thenReturn(
      Optional.of(route)
    );
    return routeFinder;
  }
}
