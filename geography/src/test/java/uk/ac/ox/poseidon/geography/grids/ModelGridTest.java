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

package uk.ac.ox.poseidon.geography.grids;

import static dev.hegel.Generators.doubles;
import static java.util.stream.Collectors.toSet;
import static java.util.stream.IntStream.range;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import dev.hegel.HegelTest;
import dev.hegel.TestCase;
import ec.util.MersenneTwisterFast;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.Envelope;

class ModelGridTest {

  private final ModelGrid modelGrid = ModelGrid.create(
    10,
    10,
    new Envelope(-5, 5, -5, 5)
  );
  private final ModelGrid worldGrid = ModelGrid.create(
    360,
    180,
    new Envelope(-180, 180, -90, 90)
  );

  @Test
  void getActiveNeighbours() {
    assertThat(
      modelGrid.getActiveNeighbours(new Cell(5, 5))
    ).containsExactlyInAnyOrder(
      new Cell(4, 4),
      new Cell(4, 5),
      new Cell(4, 6),
      new Cell(5, 4),
      new Cell(6, 6),
      new Cell(5, 6),
      new Cell(6, 4),
      new Cell(6, 5)
    );
    assertThat(
      modelGrid.getActiveNeighbours(new Cell(0, 0))
    ).containsExactlyInAnyOrder(new Cell(0, 1), new Cell(1, 0), new Cell(1, 1));
  }

  @Test
  void cellToCoordinate() {
    assertThat(modelGrid.toCoordinate(new Cell(0, 0))).isEqualTo(
      new Coordinate(-4.5, 4.5)
    );
    assertThat(modelGrid.toCoordinate(new Cell(9, 9))).isEqualTo(
      new Coordinate(4.5, -4.5)
    );
  }

  @Test
  void pointToCoordinate() {
    assertThat(modelGrid.toCoordinate(new Double2D(0, 0))).isEqualTo(
      new Coordinate(-5, 5)
    );
    assertThat(modelGrid.toCoordinate(new Double2D(10, 10))).isEqualTo(
      new Coordinate(5, -5)
    );
    assertThat(modelGrid.toCoordinate(new Double2D(-1, 11))).isEqualTo(
      new Coordinate(-6, -6)
    );
  }

  @Test
  void distanceBetweenSamePointsIsZero() {
    final Double2D london = worldGrid.toPoint(new Coordinate(-0.1278, 51.5074));

    assertThat(worldGrid.distanceInKm(london, london)).isCloseTo(
      0.0,
      within(0.0001)
    );
  }

  @Test
  void distanceBetweenLondonAndParisMatchesGreatCircleDistance() {
    final Double2D london = worldGrid.toPoint(new Coordinate(-0.1278, 51.5074));
    final Double2D paris = worldGrid.toPoint(new Coordinate(2.3522, 48.8566));

    assertThat(worldGrid.distanceInKm(london, paris)).isCloseTo(
      343.9,
      within(1.0)
    );
  }

  @Test
  void distanceAcrossEquatorMatchesGreatCircleDistance() {
    final Double2D northPoint = worldGrid.toPoint(new Coordinate(37.0, 1.0));
    final Double2D southPoint = worldGrid.toPoint(new Coordinate(37.0, -1.0));

    assertThat(worldGrid.distanceInKm(northPoint, southPoint)).isCloseTo(
      222.4,
      within(1.0)
    );
  }

  @Test
  void distanceBetweenDistantPointsMatchesGreatCircleDistance() {
    final Double2D newYork = worldGrid.toPoint(
      new Coordinate(-74.0060, 40.7128)
    );
    final Double2D sydney = worldGrid.toPoint(
      new Coordinate(151.2093, -33.8688)
    );

    assertThat(worldGrid.distanceInKm(newYork, sydney)).isCloseTo(
      15988.8,
      within(50.0)
    );
  }

  @Test
  void distanceBetweenPolesIsHalfEarthsCircumference() {
    final Double2D northPole = worldGrid.toPoint(new Coordinate(0.0, 90.0));
    final Double2D southPole = worldGrid.toPoint(new Coordinate(0.0, -90.0));

    assertThat(worldGrid.distanceInKm(northPole, southPole)).isCloseTo(
      20015.1,
      within(100.0)
    );
  }

  @HegelTest
  void distanceIsSymmetric(final TestCase testCase) {
    final Double2D firstPoint = worldGrid.toPoint(
      new Coordinate(
        testCase.draw(doubles().min(-180).max(180), "lon1"),
        testCase.draw(doubles().min(-90).max(90), "lat1")
      )
    );
    final Double2D secondPoint = worldGrid.toPoint(
      new Coordinate(
        testCase.draw(doubles().min(-180).max(180), "lon2"),
        testCase.draw(doubles().min(-90).max(90), "lat2")
      )
    );

    assertThat(worldGrid.distanceInKm(firstPoint, secondPoint)).isEqualTo(
      worldGrid.distanceInKm(secondPoint, firstPoint)
    );
  }

  @Test
  void coordinateToPoint() {
    assertThat(modelGrid.toPoint(new Coordinate(-5, 5))).isEqualTo(
      new Double2D(0, 0)
    );
    assertThat(modelGrid.toPoint(new Coordinate(5, -5))).isEqualTo(
      new Double2D(10, 10)
    );
  }

  @Test
  void coordinateToCell() {
    assertThat(modelGrid.toCell(new Coordinate(-5, 5))).isEqualTo(
      new Cell(0, 0)
    );
    assertThat(modelGrid.toCell(new Coordinate(-4.5, 4.5))).isEqualTo(
      new Cell(0, 0)
    );
    assertThat(modelGrid.toCell(new Coordinate(4.5, -4.5))).isEqualTo(
      new Cell(9, 9)
    );
    assertThat(modelGrid.toCell(new Coordinate(5, -5))).isEqualTo(
      new Cell(10, 10)
    );
  }

  @Test
  void rejectsAWestLongitudeEastOfTheEastLongitude() {
    final ModelGridFactory factory = new ModelGridFactory(1.0, 170, -170, 0, 1);
    assertThatIllegalStateException()
      .isThrownBy(() -> resolve(factory, Scope.GLOBAL_SCOPE).get())
      .withMessageContaining("antimeridian");
  }

  @Test
  void rejectsAnEmptyLongitudeRange() {
    final ModelGridFactory factory = new ModelGridFactory(1.0, 10, 10, 0, 1);

    assertThatIllegalStateException()
      .isThrownBy(() -> resolve(factory, Scope.GLOBAL_SCOPE).get())
      .withMessageContaining("antimeridian");
  }

  @Test
  void gridSizeIsTheExtentOverTheResolution() {
    final ModelGrid grid = resolve(
      new ModelGridFactory(0.5, 0, 2, 0, 1),
      Scope.GLOBAL_SCOPE
    ).get();

    assertThat(grid.getGridWidth()).isEqualTo(4);
    assertThat(grid.getGridHeight()).isEqualTo(2);
  }

  @Test
  void rejectsAnExtentThatIsNotAMultipleOfTheResolution() {
    final ModelGridFactory wide = new ModelGridFactory(0.5, 0, 1.3, 0, 1);
    final ModelGridFactory high = new ModelGridFactory(0.5, 0, 1, 0, 1.3);

    assertThatIllegalStateException()
      .isThrownBy(() -> resolve(wide, Scope.GLOBAL_SCOPE).get())
      .withMessageContaining("Width");
    assertThatIllegalStateException()
      .isThrownBy(() -> resolve(high, Scope.GLOBAL_SCOPE).get())
      .withMessageContaining("Height");
  }

  @Test
  void aCellOutsideTheGridIsReportedWithTheLargestValidCoordinates() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> modelGrid.checkIsInGrid(new Cell(10, 0)))
      .withMessageContaining("max x: 9, max y: 9");
  }

  @Test
  void allCellsOfAGridNeedAPositiveWidthAndHeight() {
    assertThatIllegalArgumentException().isThrownBy(() ->
      AbstractModelGrid.makeAllCellsArray(0, 2)
    );
    assertThatIllegalArgumentException().isThrownBy(() ->
      AbstractModelGrid.makeAllCellsArray(2, 0)
    );
    assertThat(AbstractModelGrid.makeAllCellsArray(1, 1)).containsExactly(
      new Cell(0, 0)
    );
  }

  @Test
  void crossesTheAntimeridianWithLongitudesPast180() {
    final ModelGrid modelGrid = resolve(
      new ModelGridFactory(1.0, 170, 190, 0, 1),
      Scope.GLOBAL_SCOPE
    ).get();
    assertThat(modelGrid.getGridWidth()).isEqualTo(20);
  }

  @Test
  void testCoordToXyAndBack() {
    final ModelGrid modelGrid = resolve(
      new ModelGridFactory(1.0, -171, -70, -50, 50),
      Scope.GLOBAL_SCOPE
    ).get();
    final Envelope envelope = modelGrid.getEnvelope();
    final List<Coordinate> coordinates = range(
      (int) envelope.getMinX(),
      (int) envelope.getMaxX() - 1
    )
      .mapToObj(x -> x + 0.5)
      .flatMap(x ->
        range((int) envelope.getMinY(), (int) envelope.getMaxY() - 1)
          .mapToObj(y -> y + 0.5)
          .map(y -> new Coordinate(x, y))
      )
      .toList();

    coordinates.forEach(coordinate -> {
      final Double2D xy = modelGrid.toPoint(coordinate);
      assertThat(
        modelGrid.toCoordinate(new Cell((int) xy.x, (int) xy.y))
      ).isEqualTo(coordinate);
    });
  }

  @Test
  void everyOrderedPairOfCellsHasItsOwnKey() {
    final ModelGrid grid = ModelGrid.create(3, 2, new Envelope(0, 3, 0, 2));
    final List<Cell> cells = grid.getAllCells().toList();
    final Set<Long> keys = cells
      .stream()
      .flatMap(start -> cells.stream().map(end -> grid.cellPairKey(start, end)))
      .collect(toSet());
    assertThat(keys).hasSize(cells.size() * cells.size());
  }

  @Test
  void aCellOutsideTheGridHasNoPairKey() {
    final Cell inside = new Cell(0, 0);
    final Cell outside = new Cell(10, 0);
    assertThatIllegalArgumentException().isThrownBy(() ->
      modelGrid.cellPairKey(inside, outside)
    );
    assertThatIllegalArgumentException().isThrownBy(() ->
      modelGrid.cellPairKey(outside, inside)
    );
  }

  @Test
  void coordinateValidationAcceptsInteriorAndEnvelopeBoundaries() {
    assertThatCode(() -> {
      modelGrid.checkIsInGrid(new Coordinate(0, 0));
      modelGrid.checkIsInGrid(new Coordinate(-5, 5));
      modelGrid.checkIsInGrid(new Coordinate(5, -5));
    }).doesNotThrowAnyException();
  }

  @ParameterizedTest
  @CsvSource({ "-5.1, 0", "5.1, 0", "0, -5.1", "0, 5.1" })
  void coordinateValidationRejectsCoordinatesBeyondEachEdge(
    final double lon,
    final double lat
  ) {
    final Coordinate coordinate = new Coordinate(lon, lat);

    assertThat(modelGrid.isInGrid(coordinate)).isFalse();
    assertThatIllegalArgumentException()
      .isThrownBy(() -> modelGrid.checkIsInGrid(coordinate))
      .withMessageContaining("outside of grid");
  }

  @Test
  void coordinateActivityUsesTheContainingCell() {
    final ModelGrid partiallyActiveGrid = modelGrid.withActiveCells(
      List.of(new Cell(0, 0))
    );

    assertThat(
      partiallyActiveGrid.isActive(new Coordinate(-4.75, 4.25))
    ).isTrue();
    assertThat(
      partiallyActiveGrid.isActive(new Coordinate(-3.75, 4.25))
    ).isFalse();
  }

  @Test
  void pointActivityUsesTheContainingCell() {
    final ModelGrid partiallyActiveGrid = modelGrid.withActiveCells(
      List.of(new Cell(0, 0))
    );

    assertThat(partiallyActiveGrid.isActive(new Double2D(0.25, 0.75))).isTrue();
    assertThat(
      partiallyActiveGrid.isActive(new Double2D(1.25, 0.75))
    ).isFalse();
  }

  @ParameterizedTest
  @CsvSource({ "0, 0", "2, 1" })
  void randomCellUsesBothGridDimensionsAndCanSelectInactiveCells(
    final int x,
    final int y
  ) {
    final ModelGrid partiallyActiveGrid = ModelGrid.create(
      3,
      2,
      new Envelope(0, 3, 0, 2)
    ).withActiveCells(List.of(new Cell(0, 1)));
    final MersenneTwisterFast rng = mock(MersenneTwisterFast.class);
    when(rng.nextInt(3)).thenReturn(x);
    when(rng.nextInt(2)).thenReturn(y);

    final Cell selectedCell = partiallyActiveGrid.randomCell(rng);

    assertThat(selectedCell).isEqualTo(new Cell(x, y));
    assertThat(partiallyActiveGrid.isActive(selectedCell)).isFalse();
  }

  @Test
  void continuousPointConversionScalesBothAxesAndInvertsTheVerticalAxis() {
    final ModelGrid scaledGrid = ModelGrid.create(
      4,
      3,
      new Envelope(10, 18, -6, 3)
    );

    assertThat(scaledGrid.toCoordinate(new Double2D(1.25, 2.5))).isEqualTo(
      new Coordinate(12.5, -4.5)
    );
    assertThat(scaledGrid.toPoint(new Coordinate(12.5, -4.5))).isEqualTo(
      new Double2D(1.25, 2.5)
    );
  }
}
