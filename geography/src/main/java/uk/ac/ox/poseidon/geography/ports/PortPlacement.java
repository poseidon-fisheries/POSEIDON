/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

package uk.ac.ox.poseidon.geography.ports;

import static com.google.common.base.Preconditions.checkArgument;
import static java.lang.Math.*;
import static java.util.Comparator.comparingDouble;
import static uk.ac.ox.poseidon.geography.distance.HaversineDistanceCalculator.haversineDistanceInKm;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class PortPlacement {

  private PortPlacement() {}

  static Port createPort(
    final String code,
    final String name,
    final Coordinate harbourCoordinate,
    final BathymetricGrid bathymetricGrid
  ) {
    checkArgument(
      Double.isFinite(harbourCoordinate.lon) &&
        Double.isFinite(harbourCoordinate.lat),
      "Invalid harbour coordinate %s for port %s (%s).",
      harbourCoordinate,
      name,
      code
    );
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final Double2D harbourPoint = modelGrid.toPoint(harbourCoordinate);
    final Cell harbourCell = modelGrid.toCell(harbourPoint);
    final List<Cell> coastalLandCells = Stream.concat(
      Stream.of(harbourCell),
      modelGrid.getNeighbours(harbourCell).stream()
    )
      .filter(modelGrid::isInGrid)
      .filter(bathymetricGrid::isLand)
      .filter(cell ->
        bathymetricGrid.getWaterNeighbours(cell).findAny().isPresent()
      )
      .toList();
    final Comparator<Double2D> distanceFromHarbourComparator = comparingDouble(
      point -> modelGrid.distanceInKm(harbourPoint, point)
    );
    final Double2D portPoint = coastalLandCells
      .stream()
      .flatMap(landCell ->
        bathymetricGrid
          .getWaterNeighbours(landCell)
          .flatMap(waterCell ->
            coastPointCandidates(
              landCell,
              waterCell,
              harbourCoordinate,
              harbourPoint,
              modelGrid
            )
          )
      )
      .min(
        distanceFromHarbourComparator
          .thenComparingDouble(coastPoint -> coastPoint.x)
          .thenComparingDouble(coastPoint -> coastPoint.y)
      )
      .orElseThrow(() ->
        new IllegalArgumentException(
          "No coast found in the harbour's neighbourhood for port " +
            name +
            " (" +
            code +
            ") at " +
            harbourCoordinate
        )
      );

    final Cell travelCell = coastalLandCells.contains(harbourCell)
      ? harbourCell
      : coastalLandCells
          .stream()
          .min(
            comparingDouble(landCell ->
              haversineDistanceInKm(
                harbourCoordinate,
                modelGrid.toCoordinate(landCell)
              )
            )
          )
          .orElseThrow();
    return new Port(code, name, portPoint, travelCell);
  }

  private static Stream<Double2D> coastPointCandidates(
    final Cell landCell,
    final Cell waterCell,
    final Coordinate harbourCoordinate,
    final Double2D harbourPoint,
    final ModelGrid modelGrid
  ) {
    final int x = max(landCell.getX(), waterCell.getX());
    final int y = max(landCell.getY(), waterCell.getY());
    final Stream<Double2D> coastPointCandidates;
    if (landCell.getX() == waterCell.getX()) {
      // On a parallel, distance is minimised at the harbour's longitude
      // (modulo a full turn), or at an end of the side.
      final double middleX = x + 0.5;
      final double longitudeDifferenceInDegrees =
        (harbourPoint.x - middleX) * modelGrid.getCellWidth();
      final double nearestX =
        middleX +
        IEEEremainder(longitudeDifferenceInDegrees, 360) /
          modelGrid.getCellWidth();
      coastPointCandidates = Stream.of(
        new Double2D(x, y),
        new Double2D(x + 1, y),
        new Double2D(clamp(nearestX, x, x + 1), y)
      );
    } else if (landCell.getY() == waterCell.getY()) {
      // On a meridian, maximise the spherical dot product with the harbour
      // over latitude. The maximum over this side can also be at either end.
      final double longitudeDifferenceInRadians = toRadians(
        (x - harbourPoint.x) * modelGrid.getCellWidth()
      );
      final double harbourLatitudeInRadians = toRadians(harbourCoordinate.lat);
      final double nearestLatitudeInDegrees = toDegrees(
        atan2(
          sin(harbourLatitudeInRadians),
          cos(harbourLatitudeInRadians) * cos(longitudeDifferenceInRadians)
        )
      );
      final double nearestY = modelGrid
        .toPoint(
          new Coordinate(harbourCoordinate.lon, nearestLatitudeInDegrees)
        )
        .y;
      coastPointCandidates = Stream.of(
        new Double2D(x, y),
        new Double2D(x, y + 1),
        new Double2D(x, clamp(nearestY, y, y + 1))
      );
    } else {
      coastPointCandidates = Stream.of(new Double2D(x, y));
    }
    return coastPointCandidates;
  }
}
