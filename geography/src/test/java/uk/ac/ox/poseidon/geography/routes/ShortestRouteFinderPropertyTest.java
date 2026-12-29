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

import static dev.hegel.Generators.booleans;
import static dev.hegel.Generators.doubles;
import static dev.hegel.Generators.integers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.hegel.HegelTest;
import dev.hegel.TestCase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.operation.union.UnaryUnionOp;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class ShortestRouteFinderPropertyTest {

  private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();
  private static final double LENGTH_TOLERANCE_KM = 1e-6;
  // Exact binary fractions keep lines clear of JTS covers() double-rounding
  // bugs for offsets within ~1e-16 of a pinched corner, while still hitting
  // exact vertices, edges, and near-misses.
  private static final int SUBCELL_STEPS = 1024;

  @HegelTest(testCases = 200)
  void clearLineAgreesWithJts(final TestCase testCase) {
    final GeneratedMap map = drawMap(testCase);
    final Double2D origin = drawPoint(testCase, map.width, map.height);
    final Double2D destination = drawPoint(testCase, map.width, map.height);

    assertClearLineAgreesWithJts(map.bathymetricGrid, origin, destination);
  }

  @HegelTest(testCases = 200)
  void routesMatchSlowCornerSearchAvoidLandAndGapsAndAreSymmetric(
    final TestCase testCase
  ) {
    final GeneratedMap map = drawMap(testCase);
    final Double2D origin = drawPoint(testCase, map.width, map.height);
    final Double2D destination = drawPoint(testCase, map.width, map.height);

    assertRouteMatchesSlowSearchAndIsValid(
      map.bathymetricGrid,
      origin,
      destination
    );
  }

  @HegelTest(testCases = 200)
  void cellCentreRoutesMatchCellToCellReachabilityAndNeverExceedCellToCellLength(
    final TestCase testCase
  ) {
    final GeneratedMap map = drawMap(testCase);
    final Cell originCell = new Cell(
      testCase.draw(
        integers()
          .min(0)
          .max(map.width - 1),
        "originX"
      ),
      testCase.draw(
        integers()
          .min(0)
          .max(map.height - 1),
        "originY"
      )
    );
    final Cell destinationCell = new Cell(
      testCase.draw(
        integers()
          .min(0)
          .max(map.width - 1),
        "destinationX"
      ),
      testCase.draw(
        integers()
          .min(0)
          .max(map.height - 1),
        "destinationY"
      )
    );

    assertCellCentreRouteAgreesWithCellToCell(
      map.bathymetricGrid,
      originCell,
      destinationCell
    );
  }

  private void assertClearLineAgreesWithJts(
    final BathymetricGrid bathymetricGrid,
    final Double2D origin,
    final Double2D destination
  ) {
    final ShortestRouteFinder routeFinder = new ShortestRouteFinder(
      bathymetricGrid
    );
    final WaterTopology waterTopology = WaterTopology.of(bathymetricGrid);

    assertThat(routeFinder.hasClearLine(origin, destination))
      .as(
        "line from %s to %s on %s",
        origin,
        destination,
        formatGrid(bathymetricGrid)
      )
      .isEqualTo(waterTopology.hasClearLine(origin, destination));
  }

  private void assertRouteMatchesSlowSearchAndIsValid(
    final BathymetricGrid bathymetricGrid,
    final Double2D origin,
    final Double2D destination
  ) {
    final ShortestRouteFinder routeFinder = new ShortestRouteFinder(
      bathymetricGrid
    );
    final WaterTopology waterTopology = WaterTopology.of(bathymetricGrid);
    final String gridDescription = formatGrid(bathymetricGrid);

    final Optional<Route> forwardResult = routeFinder.findRoute(
      origin,
      destination
    );
    final Optional<Route> backwardResult = routeFinder.findRoute(
      destination,
      origin
    );
    final Optional<Double> referenceLengthKm = slowShortestRouteLengthInKm(
      bathymetricGrid,
      waterTopology,
      origin,
      destination
    );

    assertThat(forwardResult.isPresent())
      .as(
        "route presence from %s to %s on %s",
        origin,
        destination,
        gridDescription
      )
      .isEqualTo(referenceLengthKm.isPresent());
    assertThat(backwardResult.isPresent())
      .as(
        "reverse route presence from %s to %s on %s",
        destination,
        origin,
        gridDescription
      )
      .isEqualTo(forwardResult.isPresent());

    if (forwardResult.isPresent()) {
      final Route forwardRoute = forwardResult.get();
      final Route backwardRoute = backwardResult.get();
      final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
      assertThat(forwardRoute.getPoints().getFirst()).isEqualTo(origin);
      assertThat(forwardRoute.getPoints().getLast()).isEqualTo(destination);
      assertThat(forwardRoute.getTotalLengthInKm())
        .as(
          "route length from %s to %s on %s",
          origin,
          destination,
          gridDescription
        )
        .isCloseTo(referenceLengthKm.get(), within(LENGTH_TOLERANCE_KM));
      assertThat(backwardRoute.getTotalLengthInKm())
        .as(
          "reverse length from %s to %s on %s",
          destination,
          origin,
          gridDescription
        )
        .isCloseTo(
          forwardRoute.getTotalLengthInKm(),
          within(LENGTH_TOLERANCE_KM)
        );

      final List<Double2D> points = forwardRoute.getPoints();
      for (int i = 0; i < points.size() - 1; i++) {
        final Double2D segmentStart = points.get(i);
        final Double2D segmentEnd = points.get(i + 1);
        assertThat(waterTopology.hasClearLine(segmentStart, segmentEnd))
          .as(
            "segment %s -> %s crosses land or a corner gap on %s",
            segmentStart,
            segmentEnd,
            gridDescription
          )
          .isTrue();
        assertThat(forwardRoute.getSegmentLengthsInKm().get(i)).isCloseTo(
          modelGrid.distanceInKm(segmentStart, segmentEnd),
          within(LENGTH_TOLERANCE_KM)
        );
      }
      for (int i = 1; i < points.size() - 1; i++) {
        final Double2D bendPoint = points.get(i);
        assertThat(waterTopology.isPinchedVertex(bendPoint))
          .as(
            "route bends at pinched corner %s on %s",
            bendPoint,
            gridDescription
          )
          .isFalse();
        assertThat(waterTopology.isBendableCorner(bendPoint))
          .as("route bends at non-corner %s on %s", bendPoint, gridDescription)
          .isTrue();
      }
    }
  }

  private void assertCellCentreRouteAgreesWithCellToCell(
    final BathymetricGrid bathymetricGrid,
    final Cell originCell,
    final Cell destinationCell
  ) {
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final RouteFinder routeFinder = new ShortestRouteFinder(bathymetricGrid);
    final Optional<Double> cellToCellLengthKm = cellToCellShortestLengthInKm(
      bathymetricGrid,
      originCell,
      destinationCell
    );
    final Optional<Route> route = routeFinder.findRoute(
      modelGrid.toPoint(originCell),
      modelGrid.toPoint(destinationCell)
    );
    final String gridDescription = formatGrid(bathymetricGrid);

    assertThat(route.isPresent())
      .as(
        "cell route presence from %s to %s on %s",
        originCell,
        destinationCell,
        gridDescription
      )
      .isEqualTo(cellToCellLengthKm.isPresent());
    if (route.isPresent()) {
      assertThat(route.get().getTotalLengthInKm())
        .as(
          "route length exceeds cell-to-cell length from %s to %s on %s",
          originCell,
          destinationCell,
          gridDescription
        )
        .isLessThanOrEqualTo(cellToCellLengthKm.get() + LENGTH_TOLERANCE_KM);
    }
  }

  private static GeneratedMap drawMap(final TestCase testCase) {
    final int width = testCase.draw(integers().min(2).max(5), "width");
    final int height = testCase.draw(integers().min(2).max(5), "height");
    final double landShare = testCase.draw(
      doubles().min(0.0).max(0.85),
      "landShare"
    );
    final double minLongitude = testCase.draw(
      doubles().min(-60.0).max(60.0),
      "minLongitude"
    );
    final double minLatitude = testCase.draw(
      doubles().min(-50.0).max(50.0),
      "minLatitude"
    );
    final double longitudeSpan = testCase.draw(
      doubles().min(1.0).max(10.0),
      "longitudeSpan"
    );
    final double latitudeSpan = testCase.draw(
      doubles().min(1.0).max(10.0),
      "latitudeSpan"
    );
    final double[][] elevations = new double[width][height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        final boolean land = testCase.draw(
          booleans(landShare),
          "land_" + x + "_" + y
        );
        elevations[x][y] = land ? 1.0 : -1.0;
      }
    }
    final ModelGrid modelGrid = ModelGrid.create(
      width,
      height,
      new Envelope(
        minLongitude,
        minLongitude + longitudeSpan,
        minLatitude,
        minLatitude + latitudeSpan
      )
    );
    return new GeneratedMap(
      width,
      height,
      new DefaultBathymetricGrid(modelGrid, elevations)
    );
  }

  private static Double2D drawPoint(
    final TestCase testCase,
    final int width,
    final int height
  ) {
    final int kind = testCase.draw(integers().min(0).max(4), "pointKind");
    return switch (kind) {
      case 0 -> new Double2D(
        testCase.draw(
          integers()
            .min(0)
            .max(width - 1),
          "cellX"
        ) + 0.5,
        testCase.draw(
          integers()
            .min(0)
            .max(height - 1),
          "cellY"
        ) + 0.5
      );
      case 1 -> new Double2D(
        testCase.draw(integers().min(0).max(width), "edgeX"),
        drawSubcellCoordinate(testCase, height, "edgeY")
      );
      case 2 -> new Double2D(
        drawSubcellCoordinate(testCase, width, "horizX"),
        testCase.draw(integers().min(0).max(height), "horizY")
      );
      case 3 -> new Double2D(
        testCase.draw(integers().min(0).max(width), "vertexX"),
        testCase.draw(integers().min(0).max(height), "vertexY")
      );
      default -> new Double2D(
        drawSubcellCoordinate(testCase, width, "freeX"),
        drawSubcellCoordinate(testCase, height, "freeY")
      );
    };
  }

  private static double drawSubcellCoordinate(
    final TestCase testCase,
    final int boundInCells,
    final String label
  ) {
    return (
      testCase.draw(
        integers()
          .min(0)
          .max(boundInCells * SUBCELL_STEPS),
        label
      ) / (double) SUBCELL_STEPS
    );
  }

  private static Optional<Double> slowShortestRouteLengthInKm(
    final BathymetricGrid bathymetricGrid,
    final WaterTopology waterTopology,
    final Double2D origin,
    final Double2D destination
  ) {
    final Optional<Double> result;
    if (
      !waterTopology.coversPoint(origin) ||
      !waterTopology.coversPoint(destination)
    ) {
      result = Optional.empty();
    } else if (origin.equals(destination)) {
      result = Optional.of(0.0);
    } else {
      final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
      final List<Double2D> nodes = new ArrayList<>();
      nodes.add(origin);
      nodes.addAll(waterTopology.bendableCorners);
      nodes.add(destination);
      final int nodeCount = nodes.size();
      final double[] distancesInKm = new double[nodeCount];
      Arrays.fill(distancesInKm, Double.POSITIVE_INFINITY);
      final boolean[] nodeIsVisited = new boolean[nodeCount];
      distancesInKm[0] = 0.0;
      for (int step = 0; step < nodeCount; step++) {
        final int bestIndex = closestUnvisitedIndex(
          distancesInKm,
          nodeIsVisited
        );
        if (bestIndex == -1 || bestIndex == nodeCount - 1) {
          break;
        }
        nodeIsVisited[bestIndex] = true;
        final double bestDistanceInKm = distancesInKm[bestIndex];
        final Double2D currentPoint = nodes.get(bestIndex);
        for (int j = 0; j < nodeCount; j++) {
          if (
            !nodeIsVisited[j] &&
            waterTopology.hasClearLine(currentPoint, nodes.get(j))
          ) {
            final double candidateDistanceInKm =
              bestDistanceInKm +
              modelGrid.distanceInKm(currentPoint, nodes.get(j));
            if (candidateDistanceInKm < distancesInKm[j]) {
              distancesInKm[j] = candidateDistanceInKm;
            }
          }
        }
      }
      final double finalDistanceInKm = distancesInKm[nodeCount - 1];
      result = Double.isFinite(finalDistanceInKm)
        ? Optional.of(finalDistanceInKm)
        : Optional.empty();
    }
    return result;
  }

  private static Optional<Double> cellToCellShortestLengthInKm(
    final BathymetricGrid bathymetricGrid,
    final Cell originCell,
    final Cell destinationCell
  ) {
    final Optional<Double> result;
    if (
      !bathymetricGrid.isWater(originCell) ||
      !bathymetricGrid.isWater(destinationCell)
    ) {
      result = Optional.empty();
    } else if (originCell.equals(destinationCell)) {
      result = Optional.of(0.0);
    } else {
      final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
      final int width = modelGrid.getGridWidth();
      final int height = modelGrid.getGridHeight();
      final int cellCount = width * height;
      final double[] distancesInKm = new double[cellCount];
      Arrays.fill(distancesInKm, Double.POSITIVE_INFINITY);
      final boolean[] cellIsVisited = new boolean[cellCount];
      final int startIndex = originCell.getX() * height + originCell.getY();
      final int endIndex =
        destinationCell.getX() * height + destinationCell.getY();
      distancesInKm[startIndex] = 0.0;
      for (int step = 0; step < cellCount; step++) {
        final int bestIndex = closestUnvisitedIndex(
          distancesInKm,
          cellIsVisited
        );
        if (bestIndex == -1 || bestIndex == endIndex) {
          break;
        }
        cellIsVisited[bestIndex] = true;
        final double bestDistanceInKm = distancesInKm[bestIndex];
        final int x = bestIndex / height;
        final int y = bestIndex % height;
        final Cell fromCell = new Cell(x, y);
        final Double2D fromCentre = modelGrid.toPoint(fromCell);
        for (int dx = -1; dx <= 1; dx++) {
          for (int dy = -1; dy <= 1; dy++) {
            final int nextX = x + dx;
            final int nextY = y + dy;
            if (
              (dx != 0 || dy != 0) &&
              isWaterAt(bathymetricGrid, width, height, nextX, nextY)
            ) {
              final boolean diagonalOpen =
                dx == 0 ||
                dy == 0 ||
                isWaterAt(bathymetricGrid, width, height, nextX, y) ||
                isWaterAt(bathymetricGrid, width, height, x, nextY);
              if (diagonalOpen) {
                final int nextIndex = nextX * height + nextY;
                if (!cellIsVisited[nextIndex]) {
                  final double candidateDistanceInKm =
                    bestDistanceInKm +
                    modelGrid.distanceInKm(
                      fromCentre,
                      modelGrid.toPoint(new Cell(nextX, nextY))
                    );
                  if (candidateDistanceInKm < distancesInKm[nextIndex]) {
                    distancesInKm[nextIndex] = candidateDistanceInKm;
                  }
                }
              }
            }
          }
        }
      }
      final double finalDistanceInKm = distancesInKm[endIndex];
      result = Double.isFinite(finalDistanceInKm)
        ? Optional.of(finalDistanceInKm)
        : Optional.empty();
    }
    return result;
  }

  private static int closestUnvisitedIndex(
    final double[] distancesInKm,
    final boolean[] isVisited
  ) {
    int bestIndex = -1;
    double bestDistanceInKm = Double.POSITIVE_INFINITY;
    for (int i = 0; i < distancesInKm.length; i++) {
      if (!isVisited[i] && distancesInKm[i] < bestDistanceInKm) {
        bestDistanceInKm = distancesInKm[i];
        bestIndex = i;
      }
    }
    return bestIndex;
  }

  private static boolean isWaterAt(
    final BathymetricGrid bathymetricGrid,
    final int width,
    final int height,
    final int x,
    final int y
  ) {
    return (
      x >= 0 &&
      y >= 0 &&
      x < width &&
      y < height &&
      bathymetricGrid.isWater(new Cell(x, y))
    );
  }

  private static String formatGrid(final BathymetricGrid bathymetricGrid) {
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final StringBuilder builder = new StringBuilder();
    for (int y = 0; y < modelGrid.getGridHeight(); y++) {
      builder.append('\n');
      for (int x = 0; x < modelGrid.getGridWidth(); x++) {
        builder.append(bathymetricGrid.isWater(new Cell(x, y)) ? '.' : '#');
      }
    }
    return builder.toString();
  }

  private record GeneratedMap(
    int width,
    int height,
    BathymetricGrid bathymetricGrid
  ) {}

  private static final class WaterTopology {

    private final Geometry waterUnion;
    private final List<Point> pinchedPoints;
    private final List<Double2D> bendableCorners;

    private WaterTopology(
      final Geometry waterUnion,
      final List<Point> pinchedPoints,
      final List<Double2D> bendableCorners
    ) {
      this.waterUnion = waterUnion;
      this.pinchedPoints = pinchedPoints;
      this.bendableCorners = bendableCorners;
    }

    static WaterTopology of(final BathymetricGrid bathymetricGrid) {
      final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
      final int width = modelGrid.getGridWidth();
      final int height = modelGrid.getGridHeight();
      final List<Geometry> waterPolygons = new ArrayList<>();
      for (int x = 0; x < width; x++) {
        for (int y = 0; y < height; y++) {
          if (bathymetricGrid.isWater(new Cell(x, y))) {
            waterPolygons.add(
              GEOMETRY_FACTORY.createPolygon(new Coordinate[] {
                new Coordinate(x, y),
                new Coordinate(x + 1, y),
                new Coordinate(x + 1, y + 1),
                new Coordinate(x, y + 1),
                new Coordinate(x, y)
              })
            );
          }
        }
      }
      final Geometry waterUnion = waterPolygons.isEmpty()
        ? GEOMETRY_FACTORY.createPolygon()
        : UnaryUnionOp.union(waterPolygons);
      final List<Point> pinchedPoints = new ArrayList<>();
      final List<Double2D> bendableCorners = new ArrayList<>();
      for (int x = 1; x < width; x++) {
        for (int y = 1; y < height; y++) {
          final boolean northWest = bathymetricGrid.isWater(
            new Cell(x - 1, y - 1)
          );
          final boolean northEast = bathymetricGrid.isWater(new Cell(x, y - 1));
          final boolean southWest = bathymetricGrid.isWater(new Cell(x - 1, y));
          final boolean southEast = bathymetricGrid.isWater(new Cell(x, y));
          final int waterCount =
            (northWest ? 1 : 0) +
            (northEast ? 1 : 0) +
            (southWest ? 1 : 0) +
            (southEast ? 1 : 0);
          if (waterCount == 2 && northWest == southEast) {
            pinchedPoints.add(
              GEOMETRY_FACTORY.createPoint(new Coordinate(x, y))
            );
          } else if (waterCount == 3) {
            bendableCorners.add(new Double2D(x, y));
          }
        }
      }
      return new WaterTopology(waterUnion, pinchedPoints, bendableCorners);
    }

    boolean coversPoint(final Double2D point) {
      return waterUnion.covers(
        GEOMETRY_FACTORY.createPoint(new Coordinate(point.x, point.y))
      );
    }

    boolean hasClearLine(final Double2D origin, final Double2D destination) {
      final boolean lineIsClear;
      if (!coversPoint(origin) || !coversPoint(destination)) {
        lineIsClear = false;
      } else if (origin.equals(destination)) {
        lineIsClear = true;
      } else {
        final LineString segment = GEOMETRY_FACTORY.createLineString(
          new Coordinate[] {
            new Coordinate(origin.x, origin.y),
            new Coordinate(destination.x, destination.y)
          }
        );
        lineIsClear =
          waterUnion.covers(segment) &&
          pinchedPoints.stream().noneMatch(segment::contains);
      }
      return lineIsClear;
    }

    boolean isPinchedVertex(final Double2D point) {
      return pinchedPoints
        .stream()
        .anyMatch(
          vertex -> vertex.getX() == point.x && vertex.getY() == point.y
        );
    }

    boolean isBendableCorner(final Double2D point) {
      return bendableCorners.contains(point);
    }
  }
}
