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
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

class TravelTimeToCellTest {

  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    4,
    4,
    new Envelope(0, 4, 0, 4)
  );
  private final Double2D vesselPoint = new Double2D(0.5, 0.5);
  private final Cell destination = new Cell(1, 1);
  private final Vessel vessel = mock(Vessel.class);
  private final Engine engine = mock(Engine.class);
  private final RouteFinder routeFinder = mock(RouteFinder.class);
  private final Function<Vessel, Engine> engineComponent = _ -> engine;
  private final TravelTimeToCell travelTimeToCell = new TravelTimeToCell(
    engineComponent,
    routeFinder
  );

  @BeforeEach
  void setUp() {
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(engine.getCruisingSpeedInKph()).thenReturn(10.0);
    when(vessel.getPoint()).thenReturn(vesselPoint);
    when(routeFinder.findRoute(vesselPoint, destination.getPoint())).thenReturn(
      Optional.of(
        new Route(
          List.of(vesselPoint, new Double2D(1.5, 0.5), destination.getPoint()),
          List.of(5.0, 5.0)
        )
      )
    );
  }

  @Test
  void matchesTheTimedRouteDurationAtCruisingSpeed() {
    final Route route = routeFinder
      .findRoute(vesselPoint, destination.getPoint())
      .orElseThrow();

    assertThat(travelTimeToCell.apply(vessel, destination)).isEqualTo(
      TimedRoute.durationAtSpeed(route, 10.0)
    );
  }

  @Test
  void readsTheVesselsCurrentPositionAndSpeedAtEachCall() {
    final Duration before = travelTimeToCell.apply(vessel, destination);
    final Double2D newPoint = new Double2D(1.5, 0.5);
    when(vessel.getPoint()).thenReturn(newPoint);
    when(engine.getCruisingSpeedInKph()).thenReturn(20.0);
    when(routeFinder.findRoute(newPoint, destination.getPoint())).thenReturn(
      Optional.of(
        new Route(List.of(newPoint, destination.getPoint()), List.of(5.0))
      )
    );

    final Duration after = travelTimeToCell.apply(vessel, destination);

    assertThat(before).isEqualTo(Duration.ofMinutes(60));
    assertThat(after).isEqualTo(Duration.ofMinutes(15));
  }

  @Test
  void givesTheTimeOfTheVesselGiven() {
    final Vessel otherVessel = mock(Vessel.class);
    final Engine otherEngine = mock(Engine.class);
    when(otherEngine.getCruisingSpeedInKph()).thenReturn(20.0);
    when(otherVessel.getPoint()).thenReturn(vesselPoint);
    final var travelTime = new TravelTimeToCell(
      travellingVessel -> travellingVessel == vessel ? engine : otherEngine,
      routeFinder
    );

    assertThat(travelTime.apply(vessel, destination)).isEqualTo(
      Duration.ofMinutes(60)
    );
    assertThat(travelTime.apply(otherVessel, destination)).isEqualTo(
      Duration.ofMinutes(30)
    );
  }

  @Test
  void aVesselAlreadyAtTheCellCentreTakesNoTime() {
    when(vessel.getPoint()).thenReturn(destination.getPoint());
    when(
      routeFinder.findRoute(destination.getPoint(), destination.getPoint())
    ).thenReturn(
      Optional.of(new Route(List.of(destination.getPoint()), List.of()))
    );

    assertThat(travelTimeToCell.apply(vessel, destination)).isEqualTo(
      Duration.ZERO
    );
  }

  @Test
  void throwsNamingBothPlacesInDegreesWhenThereIsNoRoute() {
    when(routeFinder.findRoute(vesselPoint, destination.getPoint())).thenReturn(
      Optional.empty()
    );

    assertThatThrownBy(() -> travelTimeToCell.apply(vessel, destination))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(MODEL_GRID.toCoordinate(vesselPoint).toString())
      .hasMessageContaining(
        MODEL_GRID.toCoordinate(destination.getPoint()).toString()
      )
      .hasMessageContaining("land separates them");
  }
}
