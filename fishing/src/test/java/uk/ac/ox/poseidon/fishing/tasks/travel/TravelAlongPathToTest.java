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
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.tasks.travel.TravelTasks.*;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task.Status;
import com.badlogic.gdx.ai.btree.branch.Sequence;
import com.google.common.collect.ImmutableList;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.reporters.CurrentTripDestination;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.paths.PathFinder;
import uk.ac.ox.poseidon.geography.positions.Positions;

class TravelAlongPathToTest {

  private final TravelTasks travelTasks = new TravelTasks();

  @Test
  void takesEachHopsDistanceOverTheCruisingSpeed() throws Exception {
    final DistanceCalculator distanceCalculator = mock(
      DistanceCalculator.class
    );
    when(distanceCalculator.distanceInKm(ORIGIN, DESTINATION)).thenReturn(5.0);
    final Vessel vessel = vesselCruisingAtTenKph();
    final TravelAlongPathTo task = travelingFromOriginToDestination(
      distanceCalculator
    );
    setTaskObject(task, vessel);

    task.start();
    task.execute();

    verify(vessel).setTaskDuration(Duration.ofMinutes(30));
  }

  @Test
  void takesTheFuelTheEngineBurnsOverEachHopFromTheTank() throws Exception {
    final DistanceCalculator distanceCalculator = mock(
      DistanceCalculator.class
    );
    when(distanceCalculator.distanceInKm(ORIGIN, DESTINATION)).thenReturn(5.0);
    final Vessel vessel = vesselCruisingAtTenKph();
    final TravelAlongPathTo task = travelingFromOriginToDestination(
      distanceCalculator
    );
    setTaskObject(task, vessel);

    task.start();
    task.execute();
    task.execute();

    verify(travelTasks.fuelTank()).consumeFuel(15.0);
  }

  @Test
  void resettingForgetsTheTreeTheTaskRanIn() throws Exception {
    final TravelAlongPathTo task = travelingFromOriginToDestination(
      mock(DistanceCalculator.class)
    );
    setTaskObject(task, vesselCruisingAtTenKph());

    task.resetTask();

    assertThatThrownBy(task::getObject).isInstanceOf(
      IllegalStateException.class
    );
  }

  @Test
  void travelsOutAndBackAsOneTaskInTwoPlacesOfATree() {
    final AtomicReference<LocalDateTime> now = new AtomicReference<>(NOW);
    final Positions<Vessel> positions = new Positions<>(now::get, MODEL_GRID);
    final Vessel vessel = vesselCruisingAtTenKph(positions);
    final AtomicReference<Cell> destination = new AtomicReference<>(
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
    final DistanceCalculator distanceCalculator = mock(
      DistanceCalculator.class
    );
    when(
      distanceCalculator.distanceInKm(any(Cell.class), any(Cell.class))
    ).thenReturn(5.0);
    @SuppressWarnings("unchecked")
    final PathFinder<Cell> pathFinder = mock(PathFinder.class);
    when(pathFinder.getPath(ORIGIN, DESTINATION)).thenReturn(
      Optional.of(ImmutableList.of(ORIGIN, DESTINATION))
    );
    when(pathFinder.getPath(DESTINATION, ORIGIN)).thenReturn(
      Optional.of(ImmutableList.of(DESTINATION, ORIGIN))
    );
    final List<TravelEvent> travelEvents = new ArrayList<>();
    final EventManager eventManager = new SimpleEventManager();
    eventManager.addListener(
      new SimpleListener<>(TravelEvent.class, travelEvents::add)
    );
    final TravelAlongPathTo travel = new TravelAlongPathTo(
      travelTasks::engine,
      travelTasks::fuelTank,
      pathFinder,
      distanceCalculator,
      new CurrentTripDestination(),
      (v, _) -> eventManager,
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

    assertThat(travelEvents)
      .extracting(TravelEvent::getOrigin, TravelEvent::getDestination)
      .containsExactly(tuple(ORIGIN, DESTINATION), tuple(DESTINATION, ORIGIN));
    assertThat(vessel.getCell()).isEqualTo(ORIGIN);
    assertThatThrownBy(travel::getVessel)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("read its vessel outside a step");
  }

  @Test
  void movesSteadilyAlongTheHopInItsDirection() throws Exception {
    final AtomicReference<LocalDateTime> now = new AtomicReference<>(NOW);
    final Positions<Vessel> positions = new Positions<>(now::get, MODEL_GRID);
    final DistanceCalculator distanceCalculator = mock(
      DistanceCalculator.class
    );
    when(distanceCalculator.distanceInKm(ORIGIN, DESTINATION)).thenReturn(5.0);
    final Vessel vessel = vesselCruisingAtTenKph(positions);
    @SuppressWarnings("unchecked")
    final PathFinder<Cell> pathFinder = mock(PathFinder.class);
    when(pathFinder.getPath(ORIGIN, DESTINATION)).thenReturn(
      Optional.of(ImmutableList.of(ORIGIN, DESTINATION))
    );
    final TravelAlongPathTo task = new TravelAlongPathTo(
      travelTasks::engine,
      travelTasks::fuelTank,
      pathFinder,
      distanceCalculator,
      (v, _) -> DESTINATION,
      (v, _) -> mock(EventManager.class),
      now::get
    );
    setTaskObject(task, vessel);

    task.start();
    task.execute();

    assertThat(positions.directionInRadiansOf(vessel)).contains(0.0);
    now.set(NOW.plusMinutes(15));
    assertThat(positions.positionOf(vessel)).isEqualTo(
      new sim.util.Double2D(1.0, 0.5)
    );
    now.set(NOW.plusMinutes(30));
    assertThat(positions.positionOf(vessel)).isEqualTo(
      MODEL_GRID.toPoint(DESTINATION)
    );
    assertThat(positions.directionInRadiansOf(vessel)).isEmpty();
  }

  @Test
  void failsToStartWithoutAPathToTheDestination() throws Exception {
    @SuppressWarnings("unchecked")
    final PathFinder<Cell> pathFinder = mock(PathFinder.class);
    when(pathFinder.getPath(ORIGIN, DESTINATION)).thenReturn(Optional.empty());
    final TravelAlongPathTo task = new TravelAlongPathTo(
      travelTasks::engine,
      travelTasks::fuelTank,
      pathFinder,
      mock(DistanceCalculator.class),
      (v, _) -> DESTINATION,
      (v, _) -> mock(EventManager.class),
      () -> NOW
    );
    setTaskObject(task, vesselCruisingAtTenKph());

    assertThatThrownBy(task::start)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("No path found");
  }

  @Test
  void refusesAPathThatDoesNotEndAtTheDestination() throws Exception {
    @SuppressWarnings("unchecked")
    final PathFinder<Cell> pathFinder = mock(PathFinder.class);
    when(pathFinder.getPath(ORIGIN, DESTINATION)).thenReturn(
      Optional.of(ImmutableList.of(ORIGIN))
    );
    final TravelAlongPathTo task = new TravelAlongPathTo(
      travelTasks::engine,
      travelTasks::fuelTank,
      pathFinder,
      mock(DistanceCalculator.class),
      (v, _) -> DESTINATION,
      (v, _) -> mock(EventManager.class),
      () -> NOW
    );
    setTaskObject(task, vesselCruisingAtTenKph());

    task.start();

    assertThatThrownBy(task::execute)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("does not match current destination");
  }

  private TravelAlongPathTo travelingFromOriginToDestination(
    final DistanceCalculator distanceCalculator
  ) {
    @SuppressWarnings("unchecked")
    final PathFinder<Cell> pathFinder = mock(PathFinder.class);
    when(pathFinder.getPath(ORIGIN, DESTINATION)).thenReturn(
      Optional.of(ImmutableList.of(ORIGIN, DESTINATION))
    );
    return new TravelAlongPathTo(
      travelTasks::engine,
      travelTasks::fuelTank,
      pathFinder,
      distanceCalculator,
      (v, _) -> DESTINATION,
      (v, _) -> mock(EventManager.class),
      () -> NOW
    );
  }
}
