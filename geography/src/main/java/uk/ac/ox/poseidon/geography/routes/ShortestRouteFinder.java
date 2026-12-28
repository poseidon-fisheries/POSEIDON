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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import org.locationtech.jts.algorithm.CGAlgorithmsDD;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link RouteFinder} that gives the shortest route staying on the water and
 * bending only at corners of land. Water includes its edges, so routes can
 * start and end on the coast and run along it. A route bends only at vertices
 * where exactly one of the four meeting cells is land, so no route passes
 * between two land cells that touch only at a corner.
 * <p>
 * A finder is nobody's: it depends only on its {@link BathymetricGrid}, works
 * out visibility between route corners once on construction, and remembers
 * every route it finds between places that are the same in every run on the map
 * (cell centres and points on a line between cells, where ports lie), as well
 * as when there is no route between them. The way back is remembered
 * separately, once asked for. Any route with an end anywhere else, such as a
 * FAD's position belonging to one run, is worked out each time. Nothing limits
 * the memory because the remembered answers are lasting facts about the map,
 * shared across all vessels and runs querying the finder concurrently; no run
 * keeps routes of its own.
 */
public final class ShortestRouteFinder implements RouteFinder {

  private static final double RELATIVE_HEURISTIC_SLACK = 1e-12;

  private final ModelGrid modelGrid;
  private final int widthInCells;
  private final int heightInCells;
  private final boolean[] waterCellFlags;
  private final boolean[] pinchedVertexFlags;
  private final Double2D[] routeCorners;
  private final int[][] cornerNeighbourIndices;
  private final double[][] cornerEdgeLengthsInKm;
  private final ConcurrentHashMap<PointPair, Optional<Route>> rememberedRoutes;

  /**
   * @param bathymetricGrid the map whose water cells and distances define
   *                        routes
   */
  public ShortestRouteFinder(final BathymetricGrid bathymetricGrid) {
    checkNotNull(bathymetricGrid, "bathymetricGrid must not be null");
    this.modelGrid = bathymetricGrid.getModelGrid();
    this.widthInCells = modelGrid.getGridWidth();
    this.heightInCells = modelGrid.getGridHeight();
    this.waterCellFlags = snapshotWaterCellFlags(
      bathymetricGrid,
      widthInCells,
      heightInCells
    );
    this.pinchedVertexFlags = new boolean[(widthInCells + 1) *
      (heightInCells + 1)];
    final List<Double2D> discoveredRouteCorners = new ArrayList<>();
    for (int x = 1; x < widthInCells; x++) {
      for (int y = 1; y < heightInCells; y++) {
        final boolean northWestIsWater = isWaterCell(x - 1, y - 1);
        final boolean northEastIsWater = isWaterCell(x, y - 1);
        final boolean southWestIsWater = isWaterCell(x - 1, y);
        final boolean southEastIsWater = isWaterCell(x, y);
        final int waterCellCount =
          (northWestIsWater ? 1 : 0) +
          (northEastIsWater ? 1 : 0) +
          (southWestIsWater ? 1 : 0) +
          (southEastIsWater ? 1 : 0);
        if (waterCellCount == 2 && northWestIsWater == southEastIsWater) {
          pinchedVertexFlags[vertexIndex(x, y)] = true;
        } else if (waterCellCount == 3) {
          discoveredRouteCorners.add(new Double2D(x, y));
        }
      }
    }
    this.routeCorners = discoveredRouteCorners.toArray(Double2D[]::new);
    final int cornerCount = routeCorners.length;
    final List<CornerEdges> edgesByCorner = IntStream.range(0, cornerCount)
      .parallel()
      .mapToObj(this::edgesFrom)
      .toList();
    this.cornerNeighbourIndices = new int[cornerCount][];
    this.cornerEdgeLengthsInKm = new double[cornerCount][];
    for (int i = 0; i < cornerCount; i++) {
      final CornerEdges cornerEdges = edgesByCorner.get(i);
      this.cornerNeighbourIndices[i] = cornerEdges.neighbourIndices();
      this.cornerEdgeLengthsInKm[i] = cornerEdges.edgeLengthsInKm();
    }
    this.rememberedRoutes = new ConcurrentHashMap<>();
  }

  @Override
  public Optional<Route> findRoute(
    final Double2D startPoint,
    final Double2D endPoint
  ) {
    final Double2D normalisedStartPoint = normalisePoint(startPoint);
    final Double2D normalisedEndPoint = normalisePoint(endPoint);
    final PointPair pointPair = new PointPair(
      normalisedStartPoint,
      normalisedEndPoint
    );
    final Optional<Route> rememberedRoute = rememberedRoutes.get(pointPair);
    final Optional<Route> route;
    if (rememberedRoute != null) {
      route = rememberedRoute;
    } else {
      route = computeRoute(pointPair);
      if (
        modelGrid.isInGrid(normalisedStartPoint) &&
        modelGrid.isInGrid(normalisedEndPoint) &&
        isOnGridLineOrAtCellCentre(normalisedStartPoint) &&
        isOnGridLineOrAtCellCentre(normalisedEndPoint)
      ) {
        rememberedRoutes.putIfAbsent(pointPair, route);
      }
    }
    return route;
  }

  @Override
  public ModelGrid getModelGrid() {
    return modelGrid;
  }

  boolean remembers(final Double2D startPoint, final Double2D endPoint) {
    return rememberedRoutes.containsKey(
      new PointPair(normalisePoint(startPoint), normalisePoint(endPoint))
    );
  }

  boolean hasClearLine(final Double2D firstPoint, final Double2D secondPoint) {
    final Double2D normalisedFirstPoint = normalisePoint(firstPoint);
    final Double2D normalisedSecondPoint = normalisePoint(secondPoint);
    return (
      isOnWater(normalisedFirstPoint) &&
      isOnWater(normalisedSecondPoint) &&
      hasClearLineBetweenWaterPoints(
        normalisedFirstPoint,
        normalisedSecondPoint
      )
    );
  }

  private Optional<Route> computeRoute(final PointPair pointPair) {
    final Double2D startPoint = pointPair.startPoint();
    final Double2D endPoint = pointPair.endPoint();
    final Optional<Route> route;
    if (!isOnWater(startPoint) || !isOnWater(endPoint)) {
      route = Optional.empty();
    } else if (startPoint.equals(endPoint)) {
      route = Optional.of(new Route(List.of(startPoint), List.of()));
    } else if (hasClearLineBetweenWaterPoints(startPoint, endPoint)) {
      route = Optional.of(
        new Route(
          List.of(startPoint, endPoint),
          List.of(modelGrid.distanceInKm(startPoint, endPoint))
        )
      );
    } else {
      route = searchCorners(startPoint, endPoint);
    }
    return route;
  }

  private Optional<Route> searchCorners(
    final Double2D startPoint,
    final Double2D endPoint
  ) {
    final int cornerCount = routeCorners.length;
    final double[] distancesFromStartInKm = new double[cornerCount];
    Arrays.fill(distancesFromStartInKm, Double.POSITIVE_INFINITY);
    final int[] previousCornerIndices = new int[cornerCount];
    Arrays.fill(previousCornerIndices, -1);
    final boolean[] cornerIsSettled = new boolean[cornerCount];
    final PriorityQueue<SearchNode> frontier = new PriorityQueue<>();

    seedFrontier(startPoint, endPoint, distancesFromStartInKm, frontier);

    double bestTotalLengthInKm = Double.POSITIVE_INFINITY;
    int bestFinalCornerIndex = -1;
    while (!frontier.isEmpty()) {
      final SearchNode node = frontier.poll();
      if (
        node.estimatedTotalLengthInKm() >
        bestTotalLengthInKm * (1.0 + RELATIVE_HEURISTIC_SLACK)
      ) {
        break;
      }
      final int cornerIndex = node.cornerIndex();
      if (cornerIsSettled[cornerIndex]) {
        continue;
      }
      cornerIsSettled[cornerIndex] = true;
      final Double2D corner = routeCorners[cornerIndex];
      if (hasClearLineBetweenWaterPoints(corner, endPoint)) {
        final double candidateTotalLengthInKm =
          node.distanceFromStartInKm() +
          modelGrid.distanceInKm(corner, endPoint);
        if (candidateTotalLengthInKm < bestTotalLengthInKm) {
          bestTotalLengthInKm = candidateTotalLengthInKm;
          bestFinalCornerIndex = cornerIndex;
        }
      }
      final int[] neighbourIndices = cornerNeighbourIndices[cornerIndex];
      final double[] edgeLengthsInKm = cornerEdgeLengthsInKm[cornerIndex];
      for (int i = 0; i < neighbourIndices.length; i++) {
        final int neighbourIndex = neighbourIndices[i];
        if (!cornerIsSettled[neighbourIndex]) {
          final double candidateDistanceInKm =
            node.distanceFromStartInKm() + edgeLengthsInKm[i];
          if (candidateDistanceInKm < distancesFromStartInKm[neighbourIndex]) {
            distancesFromStartInKm[neighbourIndex] = candidateDistanceInKm;
            previousCornerIndices[neighbourIndex] = cornerIndex;
            final double estimatedTotalLengthInKm =
              candidateDistanceInKm +
              modelGrid.distanceInKm(routeCorners[neighbourIndex], endPoint);
            frontier.add(
              new SearchNode(
                neighbourIndex,
                estimatedTotalLengthInKm,
                candidateDistanceInKm
              )
            );
          }
        }
      }
    }
    return bestFinalCornerIndex == -1
      ? Optional.empty()
      : Optional.of(
          reconstructRoute(
            startPoint,
            endPoint,
            previousCornerIndices,
            bestFinalCornerIndex
          )
        );
  }

  private void seedFrontier(
    final Double2D startPoint,
    final Double2D endPoint,
    final double[] distancesFromStartInKm,
    final PriorityQueue<SearchNode> frontier
  ) {
    final int startCornerIndex = findCornerIndex(startPoint);
    if (startCornerIndex != -1) {
      distancesFromStartInKm[startCornerIndex] = 0.0;
      frontier.add(
        new SearchNode(
          startCornerIndex,
          modelGrid.distanceInKm(startPoint, endPoint),
          0.0
        )
      );
    } else {
      for (int i = 0; i < routeCorners.length; i++) {
        final Double2D corner = routeCorners[i];
        if (hasClearLineBetweenWaterPoints(startPoint, corner)) {
          final double distanceFromStartInKm = modelGrid.distanceInKm(
            startPoint,
            corner
          );
          distancesFromStartInKm[i] = distanceFromStartInKm;
          final double estimatedTotalLengthInKm =
            distanceFromStartInKm + modelGrid.distanceInKm(corner, endPoint);
          frontier.add(
            new SearchNode(i, estimatedTotalLengthInKm, distanceFromStartInKm)
          );
        }
      }
    }
  }

  private int findCornerIndex(final Double2D point) {
    int matchingCornerIndex = -1;
    for (int i = 0; i < routeCorners.length; i++) {
      if (routeCorners[i].equals(point)) {
        matchingCornerIndex = i;
        break;
      }
    }
    return matchingCornerIndex;
  }

  private Route reconstructRoute(
    final Double2D startPoint,
    final Double2D endPoint,
    final int[] previousCornerIndices,
    final int finalCornerIndex
  ) {
    final List<Double2D> cornerSequence = new ArrayList<>();
    int cornerIndex = finalCornerIndex;
    while (cornerIndex != -1) {
      cornerSequence.add(routeCorners[cornerIndex]);
      cornerIndex = previousCornerIndices[cornerIndex];
    }
    Collections.reverse(cornerSequence);
    final List<Double2D> points = new ArrayList<>(cornerSequence.size() + 2);
    if (!cornerSequence.getFirst().equals(startPoint)) {
      points.add(startPoint);
    }
    points.addAll(cornerSequence);
    if (!cornerSequence.getLast().equals(endPoint)) {
      points.add(endPoint);
    }
    final List<Double> segmentLengthsInKm = new ArrayList<>(points.size() - 1);
    for (int i = 1; i < points.size(); i++) {
      segmentLengthsInKm.add(
        modelGrid.distanceInKm(points.get(i - 1), points.get(i))
      );
    }
    return new Route(points, segmentLengthsInKm);
  }

  private CornerEdges edgesFrom(final int sourceIndex) {
    final Double2D sourceCorner = routeCorners[sourceIndex];
    final int cornerCount = routeCorners.length;
    final int[] visibleNeighbourIndices = new int[cornerCount];
    final double[] visibleEdgeLengthsInKm = new double[cornerCount];
    int edgeCount = 0;
    for (int targetIndex = 0; targetIndex < cornerCount; targetIndex++) {
      if (targetIndex != sourceIndex) {
        final Double2D targetCorner = routeCorners[targetIndex];
        if (hasClearLineBetweenWaterPoints(sourceCorner, targetCorner)) {
          visibleNeighbourIndices[edgeCount] = targetIndex;
          visibleEdgeLengthsInKm[edgeCount] = modelGrid.distanceInKm(
            sourceCorner,
            targetCorner
          );
          edgeCount++;
        }
      }
    }
    return new CornerEdges(
      Arrays.copyOf(visibleNeighbourIndices, edgeCount),
      Arrays.copyOf(visibleEdgeLengthsInKm, edgeCount)
    );
  }

  private boolean hasClearLineBetweenWaterPoints(
    final Double2D firstPoint,
    final Double2D secondPoint
  ) {
    final boolean lineIsClear;
    if (firstPoint.equals(secondPoint)) {
      lineIsClear = true;
    } else if (firstPoint.x == secondPoint.x) {
      lineIsClear = hasClearVerticalLine(firstPoint, secondPoint);
    } else if (firstPoint.y == secondPoint.y) {
      lineIsClear = hasClearHorizontalLine(firstPoint, secondPoint);
    } else {
      lineIsClear = hasClearDiagonalLine(firstPoint, secondPoint);
    }
    return lineIsClear;
  }

  private boolean hasClearVerticalLine(
    final Double2D firstPoint,
    final Double2D secondPoint
  ) {
    final double lowY = Math.min(firstPoint.y, secondPoint.y);
    final double highY = Math.max(firstPoint.y, secondPoint.y);
    final double floorX = Math.floor(firstPoint.x);
    final int column = (int) floorX;
    final boolean isOnGridLine = firstPoint.x == floorX;
    final int startRow = (int) Math.floor(lowY);
    final int endRow = (int) Math.ceil(highY);
    boolean lineIsClear = true;
    for (int row = startRow; row < endRow; row++) {
      if (
        !(
          isWaterCell(column, row) ||
          (isOnGridLine && isWaterCell(column - 1, row))
        )
      ) {
        lineIsClear = false;
        break;
      }
    }
    if (lineIsClear && isOnGridLine) {
      for (int vertexY = startRow + 1; vertexY < endRow; vertexY++) {
        if (isPinchedVertex(column, vertexY)) {
          lineIsClear = false;
          break;
        }
      }
    }
    return lineIsClear;
  }

  private boolean hasClearHorizontalLine(
    final Double2D firstPoint,
    final Double2D secondPoint
  ) {
    final double lowX = Math.min(firstPoint.x, secondPoint.x);
    final double highX = Math.max(firstPoint.x, secondPoint.x);
    final double floorY = Math.floor(firstPoint.y);
    final int row = (int) floorY;
    final boolean isOnGridLine = firstPoint.y == floorY;
    final int startColumn = (int) Math.floor(lowX);
    final int endColumn = (int) Math.ceil(highX);
    boolean lineIsClear = true;
    for (int column = startColumn; column < endColumn; column++) {
      if (
        !(
          isWaterCell(column, row) ||
          (isOnGridLine && isWaterCell(column, row - 1))
        )
      ) {
        lineIsClear = false;
        break;
      }
    }
    if (lineIsClear && isOnGridLine) {
      for (int vertexX = startColumn + 1; vertexX < endColumn; vertexX++) {
        if (isPinchedVertex(vertexX, row)) {
          lineIsClear = false;
          break;
        }
      }
    }
    return lineIsClear;
  }

  private boolean hasClearDiagonalLine(
    final Double2D firstPoint,
    final Double2D secondPoint
  ) {
    final Double2D westPoint =
      firstPoint.x < secondPoint.x ? firstPoint : secondPoint;
    final Double2D eastPoint =
      firstPoint.x < secondPoint.x ? secondPoint : firstPoint;
    final int stepY = eastPoint.y > westPoint.y ? 1 : -1;
    final double floorWestPointY = Math.floor(westPoint.y);
    int cellX = (int) Math.floor(westPoint.x);
    int cellY =
      westPoint.y == floorWestPointY && stepY < 0
        ? (int) floorWestPointY - 1
        : (int) floorWestPointY;
    boolean lineIsClear = true;
    while (lineIsClear) {
      if (!isWaterCell(cellX, cellY)) {
        lineIsClear = false;
        break;
      }
      final int nextGridX = cellX + 1;
      final int nextGridY = stepY > 0 ? cellY + 1 : cellY;
      final boolean reachedEastPointX = nextGridX >= eastPoint.x;
      final boolean reachedEastPointY =
        stepY > 0 ? nextGridY >= eastPoint.y : nextGridY <= eastPoint.y;
      if (reachedEastPointX && reachedEastPointY) {
        break;
      }
      final int orientation = CGAlgorithmsDD.orientationIndex(
        westPoint.x,
        westPoint.y,
        eastPoint.x,
        eastPoint.y,
        nextGridX,
        nextGridY
      );
      if (orientation == 0) {
        if (nextGridX == eastPoint.x) {
          break;
        }
        if (isPinchedVertex(nextGridX, nextGridY)) {
          lineIsClear = false;
          break;
        }
        cellX = nextGridX;
        cellY += stepY;
      } else if (orientation * stepY > 0) {
        cellX = nextGridX;
      } else {
        cellY += stepY;
      }
    }
    return lineIsClear;
  }

  private boolean isOnWater(final Double2D point) {
    final boolean pointIsOnWater;
    if (
      point.x < 0.0 ||
      point.x > widthInCells ||
      point.y < 0.0 ||
      point.y > heightInCells
    ) {
      pointIsOnWater = false;
    } else {
      final double floorX = Math.floor(point.x);
      final double floorY = Math.floor(point.y);
      final int minX = point.x == floorX ? (int) floorX - 1 : (int) floorX;
      final int maxX = (int) floorX;
      final int minY = point.y == floorY ? (int) floorY - 1 : (int) floorY;
      final int maxY = (int) floorY;
      pointIsOnWater =
        isWaterCell(minX, minY) ||
        isWaterCell(maxX, minY) ||
        isWaterCell(minX, maxY) ||
        isWaterCell(maxX, maxY);
    }
    return pointIsOnWater;
  }

  private boolean isWaterCell(final int x, final int y) {
    return (
      x >= 0 &&
      y >= 0 &&
      x < widthInCells &&
      y < heightInCells &&
      waterCellFlags[x * heightInCells + y]
    );
  }

  private boolean isPinchedVertex(final int x, final int y) {
    return pinchedVertexFlags[vertexIndex(x, y)];
  }

  private int vertexIndex(final int x, final int y) {
    return x * (heightInCells + 1) + y;
  }

  private static boolean[] snapshotWaterCellFlags(
    final BathymetricGrid bathymetricGrid,
    final int widthInCells,
    final int heightInCells
  ) {
    final boolean[] waterCellFlags = new boolean[widthInCells * heightInCells];
    for (int x = 0; x < widthInCells; x++) {
      for (int y = 0; y < heightInCells; y++) {
        waterCellFlags[x * heightInCells + y] = bathymetricGrid.isWater(
          new Cell(x, y)
        );
      }
    }
    return waterCellFlags;
  }

  @SuppressWarnings("MagicNumber")
  @SuppressFBWarnings(
    value = "FE_FLOATING_POINT_EQUALITY",
    justification = "Exact match against integer grid lines and half-integer cell centres."
  )
  private static boolean isOnGridLineOrAtCellCentre(final Double2D point) {
    final double floorX = Math.floor(point.x);
    final double floorY = Math.floor(point.y);
    return (
      point.x == floorX ||
      point.y == floorY ||
      (point.x - floorX == 0.5 && point.y - floorY == 0.5)
    );
  }

  private static Double2D normalisePoint(final Double2D point) {
    checkNotNull(point, "point must not be null");
    checkArgument(
      Double.isFinite(point.x) && Double.isFinite(point.y),
      "Point coordinates must be finite, but was %s.",
      point
    );
    return new Double2D(
      point.x == 0.0 ? 0.0 : point.x,
      point.y == 0.0 ? 0.0 : point.y
    );
  }

  private record PointPair(Double2D startPoint, Double2D endPoint) {}

  private record CornerEdges(
    int[] neighbourIndices,
    double[] edgeLengthsInKm
  ) {}

  private record SearchNode(
    int cornerIndex,
    double estimatedTotalLengthInKm,
    double distanceFromStartInKm
  ) implements Comparable<SearchNode> {
    @Override
    public int compareTo(final SearchNode otherNode) {
      int comparison = Double.compare(
        estimatedTotalLengthInKm,
        otherNode.estimatedTotalLengthInKm
      );
      if (comparison == 0) {
        comparison = Double.compare(
          distanceFromStartInKm,
          otherNode.distanceFromStartInKm
        );
      }
      if (comparison == 0) {
        comparison = Integer.compare(cornerIndex, otherNode.cornerIndex);
      }
      return comparison;
    }
  }
}
