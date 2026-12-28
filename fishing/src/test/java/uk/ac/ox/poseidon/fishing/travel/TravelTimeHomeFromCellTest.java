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

package uk.ac.ox.poseidon.fishing.travel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

class TravelTimeHomeFromCellTest {

  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    4,
    4,
    new Envelope(0, 4, 0, 4)
  );
  private final Cell cell = new Cell(1, 1);
  private final Double2D portPoint = new Double2D(2.0, 2.5);
  private final Port homePort = mock(Port.class);
  private final Vessel vessel = mock(Vessel.class);
  private final Engine engine = mock(Engine.class);
  private final RouteFinder routeFinder = mock(RouteFinder.class);
  private final Function<Vessel, Engine> engineComponent = _ -> engine;
  private final TravelTimeHomeFromCell travelTimeHomeFromCell =
    new TravelTimeHomeFromCell(engineComponent, routeFinder);

  @BeforeEach
  void setUp() {
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(engine.getCruisingSpeedInKph()).thenReturn(10.0);
    when(homePort.getPoint()).thenReturn(portPoint);
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    when(routeFinder.findRoute(cell.getPoint(), portPoint)).thenReturn(
      Optional.of(
        new Route(
          List.of(cell.getPoint(), new Double2D(1.5, 2.5), portPoint),
          List.of(5.0, 5.0)
        )
      )
    );
  }

  @Test
  void matchesTheTimedRouteDurationAtCruisingSpeed() {
    final Route route = routeFinder
      .findRoute(cell.getPoint(), portPoint)
      .orElseThrow();

    assertThat(travelTimeHomeFromCell.apply(vessel, cell)).isEqualTo(
      TimedRoute.durationAtSpeed(route, 10.0)
    );
  }

  @Test
  void doesNotDependOnWhereTheVesselIs() {
    when(vessel.getPoint()).thenReturn(portPoint);

    assertThat(travelTimeHomeFromCell.apply(vessel, cell)).isEqualTo(
      Duration.ofMinutes(60)
    );
  }

  @Test
  void readsTheVesselsHomePortAndSpeedAtEachCall() {
    final Duration before = travelTimeHomeFromCell.apply(vessel, cell);
    final Port otherPort = mock(Port.class);
    final Double2D otherPoint = new Double2D(3.0, 3.5);
    when(otherPort.getPoint()).thenReturn(otherPoint);
    when(vessel.getHomePort()).thenReturn(Optional.of(otherPort));
    when(engine.getCruisingSpeedInKph()).thenReturn(20.0);
    when(routeFinder.findRoute(cell.getPoint(), otherPoint)).thenReturn(
      Optional.of(new Route(List.of(cell.getPoint(), otherPoint), List.of(5.0)))
    );

    final Duration after = travelTimeHomeFromCell.apply(vessel, cell);

    assertThat(before).isEqualTo(Duration.ofMinutes(60));
    assertThat(after).isEqualTo(Duration.ofMinutes(15));
  }

  @Test
  void givesTheTimeOfTheVesselGiven() {
    final Vessel otherVessel = mock(Vessel.class);
    final Engine otherEngine = mock(Engine.class);
    when(otherEngine.getCruisingSpeedInKph()).thenReturn(20.0);
    when(otherVessel.getHomePort()).thenReturn(Optional.of(homePort));
    final var travelTime = new TravelTimeHomeFromCell(
      travellingVessel -> travellingVessel == vessel ? engine : otherEngine,
      routeFinder
    );

    assertThat(travelTime.apply(vessel, cell)).isEqualTo(
      Duration.ofMinutes(60)
    );
    assertThat(travelTime.apply(otherVessel, cell)).isEqualTo(
      Duration.ofMinutes(30)
    );
  }

  @Test
  void throwsNamingBothPlacesInDegreesWhenThereIsNoRoute() {
    when(routeFinder.findRoute(cell.getPoint(), portPoint)).thenReturn(
      Optional.empty()
    );

    assertThatThrownBy(() -> travelTimeHomeFromCell.apply(vessel, cell))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(MODEL_GRID.toCoordinate(cell.getPoint()).toString())
      .hasMessageContaining(MODEL_GRID.toCoordinate(portPoint).toString())
      .hasMessageContaining("land separates them");
  }

  @Test
  void throwsWhenTheVesselHasNoModelledHomePort() {
    when(vessel.getHomePort()).thenReturn(Optional.empty());

    assertThatThrownBy(() ->
      travelTimeHomeFromCell.apply(vessel, cell)
    ).isInstanceOf(IllegalStateException.class);
  }
}
