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

package uk.ac.ox.poseidon.geography.routes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.routes.Factories.shortestRouteFinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class ShortestRouteFinderTest {

  static BathymetricGrid gridFromRows(
    final Envelope envelope,
    final String... rows
  ) {
    final int height = rows.length;
    final int width = rows[0].length();
    final double[][] elevations = new double[width][height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        elevations[x][y] = rows[y].charAt(x) == '#' ? 1.0 : -1.0;
      }
    }
    return new DefaultBathymetricGrid(
      ModelGrid.create(width, height, envelope),
      elevations
    );
  }

  static BathymetricGrid gridFromRows(final String... rows) {
    return gridFromRows(
      new Envelope(0, rows[0].length(), 40, 40 + rows.length),
      rows
    );
  }

  @Test
  void exposesItsModelGrid() {
    final BathymetricGrid bathymetricGrid = gridFromRows("..", "..");

    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);

    assertThat(routeFinder.getModelGrid()).isSameAs(
      bathymetricGrid.getModelGrid()
    );
  }

  @Test
  void routeFromWaterPointToItselfHasNoLength() {
    final BathymetricGrid bathymetricGrid = gridFromRows(".#", "..");
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D coastPoint = new Double2D(1.0, 0.5);

    final Optional<Route> route = routeFinder.findRoute(coastPoint, coastPoint);

    assertThat(route).isPresent();
    assertThat(route.get().getPoints()).containsExactly(coastPoint);
    assertThat(route.get().getSegmentLengthsInKm()).isEmpty();
    assertThat(route.get().getTotalLengthInKm()).isZero();
  }

  @Test
  void returnsEmptyForInlandOrOutsideGridEndpoints() {
    final BathymetricGrid bathymetricGrid = gridFromRows(".#", "..");
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D waterPoint = new Double2D(0.5, 0.5);
    final Double2D inlandPoint = new Double2D(1.5, 0.5);
    final Double2D outsidePoint = new Double2D(-0.1, 0.5);

    assertThat(routeFinder.findRoute(inlandPoint, waterPoint)).isEmpty();
    assertThat(routeFinder.findRoute(waterPoint, inlandPoint)).isEmpty();
    assertThat(routeFinder.findRoute(inlandPoint, inlandPoint)).isEmpty();
    assertThat(routeFinder.findRoute(outsidePoint, waterPoint)).isEmpty();
  }

  @Test
  void rejectsNonFiniteEndpoints() {
    final BathymetricGrid bathymetricGrid = gridFromRows("..", "..");
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D waterPoint = new Double2D(0.5, 0.5);

    assertThatIllegalArgumentException().isThrownBy(() ->
      routeFinder.findRoute(new Double2D(Double.NaN, 0.5), waterPoint)
    );
    assertThatIllegalArgumentException().isThrownBy(() ->
      routeFinder.findRoute(
        waterPoint,
        new Double2D(0.5, Double.POSITIVE_INFINITY)
      )
    );
  }

  @Test
  void waterIncludesItsEdgeAndRoutesCanStartEndAndRunAlongCoast() {
    final BathymetricGrid bathymetricGrid = gridFromRows("####", "....");
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D westCoast = new Double2D(0.25, 1.0);
    final Double2D eastCoast = new Double2D(3.75, 1.0);

    final Route route = routeFinder
      .findRoute(westCoast, eastCoast)
      .orElseThrow();

    assertThat(route.getPoints()).containsExactly(westCoast, eastCoast);
    assertThat(route.getSegmentLengthsInKm()).containsExactly(
      modelGrid.distanceInKm(westCoast, eastCoast)
    );
  }

  @Test
  void roundsAHeadlandAtItsLandCorner() {
    final BathymetricGrid bathymetricGrid = gridFromRows(".#.", ".#.", "...");
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D westSide = new Double2D(0.5, 0.5);
    final Double2D eastSide = new Double2D(2.5, 0.5);
    final Double2D southWestTip = new Double2D(1.0, 2.0);
    final Double2D southEastTip = new Double2D(2.0, 2.0);

    final Route route = routeFinder.findRoute(westSide, eastSide).orElseThrow();

    assertThat(route.getPoints()).containsExactly(
      westSide,
      southWestTip,
      southEastTip,
      eastSide
    );
    assertThat(route.getSegmentLengthsInKm()).containsExactly(
      modelGrid.distanceInKm(westSide, southWestTip),
      modelGrid.distanceInKm(southWestTip, southEastTip),
      modelGrid.distanceInKm(southEastTip, eastSide)
    );
    assertThat(route.getTotalLengthInKm()).isCloseTo(
      route
        .getSegmentLengthsInKm()
        .stream()
        .mapToDouble(Double::doubleValue)
        .sum(),
      within(1e-12)
    );
  }

  @Test
  void doesNotPassBetweenTwoLandCellsTouchingOnlyAtACorner() {
    final BathymetricGrid blockedGrid = gridFromRows(".#", "#.");
    final RouteFinder blockedFinder = new ShortestRouteFinder(blockedGrid);

    assertThat(
      blockedFinder.findRoute(new Double2D(0.5, 0.5), new Double2D(1.5, 1.5))
    ).isEmpty();
    assertThat(
      blockedFinder.findRoute(new Double2D(0.0, 1.0), new Double2D(2.0, 1.0))
    ).isEmpty();
    assertThat(
      blockedFinder.findRoute(new Double2D(1.0, 0.0), new Double2D(1.0, 2.0))
    ).isEmpty();

    final BathymetricGrid isolatedCorner = gridFromRows(".#.", "#..", "...");
    final RouteFinder isolatedFinder = new ShortestRouteFinder(isolatedCorner);
    final Double2D northWest = new Double2D(0.5, 0.5);
    final Double2D southEast = new Double2D(2.5, 0.5);

    assertThat(isolatedFinder.findRoute(northWest, southEast)).isEmpty();
  }

  @Test
  void blocksLineGrazingLandBySubnormalAmountNearPinchedCorner() {
    final BathymetricGrid bathymetricGrid = gridFromRows(".#.", "..#");
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D southWestWater = new Double2D(1.5, 1.5);

    assertThat(
      routeFinder.findRoute(new Double2D(3.0, 1e-16), southWestWater)
    ).isEmpty();
    assertThat(
      routeFinder.findRoute(
        new Double2D(3.0, 5.39938940186529E-309),
        southWestWater
      )
    ).isEmpty();
  }

  @Test
  void goesAroundTwoLandCellsTouchingAtACornerWhenADetourExists() {
    final BathymetricGrid bathymetricGrid = gridFromRows(
      "...#",
      ".#..",
      "..#.",
      "...."
    );
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D insideCorner = new Double2D(1.5, 2.5);
    final Double2D farSide = new Double2D(2.5, 1.5);

    final Route route = routeFinder
      .findRoute(insideCorner, farSide)
      .orElseThrow();

    assertThat(route.getPoints()).doesNotContain(new Double2D(2.0, 2.0));
  }

  @Test
  void portAtPinchedCornerHasRoutesOnBothSidesAndNoRoutePassesThroughIt() {
    final BathymetricGrid bathymetricGrid = gridFromRows(
      ".#..",
      "#..#",
      "...."
    );
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D portAtCorner = new Double2D(1.0, 1.0);
    final Double2D northWestWater = new Double2D(0.5, 0.5);
    final Double2D southEastWater = new Double2D(1.5, 1.5);

    assertThat(routeFinder.findRoute(portAtCorner, northWestWater)).isPresent();
    assertThat(routeFinder.findRoute(portAtCorner, southEastWater)).isPresent();
    assertThat(routeFinder.findRoute(northWestWater, southEastWater)).isEmpty();
  }

  @Test
  void portOnNeckOfLandRoutesDirectlyOnItsSideAndGoesAroundToOtherSide() {
    final BathymetricGrid bathymetricGrid = gridFromRows(".#.", ".#.", "...");
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D portOnEastSide = new Double2D(2.0, 0.5);
    final Double2D eastWater = new Double2D(2.5, 0.5);
    final Double2D westWater = new Double2D(0.5, 0.5);

    final Route toEast = routeFinder
      .findRoute(portOnEastSide, eastWater)
      .orElseThrow();
    final Route toWest = routeFinder
      .findRoute(portOnEastSide, westWater)
      .orElseThrow();

    assertThat(toEast.getPoints()).containsExactly(portOnEastSide, eastWater);
    assertThat(toWest.getPoints()).containsExactly(
      portOnEastSide,
      new Double2D(2.0, 2.0),
      new Double2D(1.0, 2.0),
      westWater
    );
  }

  @Test
  void waterExcludedFromBiologyIsStillNavigable() {
    final ModelGrid inactiveMiddle = ModelGrid.create(
      3,
      1,
      new Envelope(0, 3, 40, 41)
    ).withActiveCells(List.of(new Cell(0, 0), new Cell(2, 0)));
    final BathymetricGrid bathymetricGrid = new DefaultBathymetricGrid(
      inactiveMiddle,
      new double[][] { { -1 }, { -1 }, { -1 } }
    );
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Double2D west = new Double2D(0.5, 0.5);
    final Double2D east = new Double2D(2.5, 0.5);

    final Route route = routeFinder.findRoute(west, east).orElseThrow();

    assertThat(route.getPoints()).containsExactly(west, east);
  }

  @Test
  void factorySharesOneFinderForSameGlobalMapAndBuildsAnotherForDifferentMap() {
    final BathymetricGrid firstMap = gridFromRows("..", "..");
    final BathymetricGrid secondMap = gridFromRows(".#", "..");
    final var firstFactory = shortestRouteFinder(globally(firstMap));
    final var secondFactory = shortestRouteFinder(globally(secondMap));

    final ShortestRouteFinder firstFinder = resolve(
      firstFactory,
      GLOBAL_SCOPE
    ).get();
    final ShortestRouteFinder sameFirstFinder = resolve(
      firstFactory,
      GLOBAL_SCOPE
    ).get();
    final ShortestRouteFinder secondFinder = resolve(
      secondFactory,
      GLOBAL_SCOPE
    ).get();

    assertThat(sameFirstFinder).isSameAs(firstFinder);
    assertThat(secondFinder).isNotSameAs(firstFinder);
  }

  @Test
  void cachesRoutesUpToMaximumSize() {
    final BathymetricGrid bathymetricGrid = gridFromRows("....", "....");
    final ShortestRouteFinder routeFinder = new ShortestRouteFinder(
      bathymetricGrid,
      2
    );
    final Double2D origin = new Double2D(0.5, 0.5);

    final Route firstRoute = routeFinder
      .findRoute(origin, new Double2D(1.5, 0.5))
      .orElseThrow();
    final Route secondRoute = routeFinder
      .findRoute(origin, new Double2D(2.5, 0.5))
      .orElseThrow();
    final Route thirdRoute = routeFinder
      .findRoute(origin, new Double2D(3.5, 0.5))
      .orElseThrow();
    final Route firstRouteAgain = routeFinder
      .findRoute(origin, new Double2D(1.5, 0.5))
      .orElseThrow();
    routeFinder.cleanUpCache();

    assertThat(firstRouteAgain).isEqualTo(firstRoute);
    assertThat(secondRoute.getTotalLengthInKm()).isPositive();
    assertThat(thirdRoute.getTotalLengthInKm()).isPositive();
    assertThat(routeFinder.cachedRouteCount()).isLessThanOrEqualTo(2);
  }

  @Test
  void handlesConcurrentQueriesAndMatchesSequentialResults() throws Exception {
    final BathymetricGrid bathymetricGrid = gridFromRows(
      "..#..",
      ".##..",
      "....#",
      ".#..."
    );
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final List<Double2D[]> queries = List.of(
      new Double2D[] { new Double2D(0.5, 0.5), new Double2D(3.5, 0.5) },
      new Double2D[] { new Double2D(0.5, 1.5), new Double2D(4.5, 3.5) },
      new Double2D[] { new Double2D(3.5, 0.5), new Double2D(0.5, 0.5) },
      new Double2D[] { new Double2D(0.5, 3.5), new Double2D(3.5, 1.5) }
    );
    final List<Optional<Route>> expectedRoutes = queries
      .stream()
      .map(query -> routeFinder.findRoute(query[0], query[1]))
      .toList();
    final RouteFinder concurrentFinder = new ShortestRouteFinder(
      bathymetricGrid
    );

    try (final ExecutorService executor = Executors.newFixedThreadPool(4)) {
      final List<Callable<Optional<Route>>> tasks = new ArrayList<>();
      for (int round = 0; round < 20; round++) {
        for (final Double2D[] query : queries) {
          tasks.add(() -> concurrentFinder.findRoute(query[0], query[1]));
        }
      }
      final List<Future<Optional<Route>>> futures = executor.invokeAll(tasks);
      for (int i = 0; i < futures.size(); i++) {
        assertThat(futures.get(i).get()).isEqualTo(
          expectedRoutes.get(i % queries.size())
        );
      }
    }
  }
}
