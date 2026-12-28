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

package uk.ac.ox.poseidon.geography.distance;

import static dev.hegel.Generators.doubles;
import static javax.measure.MetricPrefix.KILO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static tech.units.indriya.quantity.Quantities.getQuantity;
import static tech.units.indriya.unit.Units.METRE;

import dev.hegel.HegelTest;
import dev.hegel.TestCase;
import java.util.logging.Filter;
import java.util.logging.LogManager;
import javax.measure.Quantity;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

class EquirectangularDistanceCalculatorTest {

  private final EquirectangularDistanceCalculator equirectangularDistance =
    new EquirectangularDistanceCalculator(mock(ModelGrid.class));

  @Test
  void testDistanceDifferentPoints() {
    final Coordinate oxford = new Coordinate(-1.254, 51.751);
    final Coordinate london = new Coordinate(-0.1278, 51.5074);
    assertCloseTo(
      getQuantity(82, KILO(METRE)),
      equirectangularDistance.distance(oxford, london),
      getQuantity(350, METRE)
    );
  }

  @Test
  void testDistanceAcrossEquator() {
    final Coordinate pointA = new Coordinate(0, 1);
    final Coordinate pointB = new Coordinate(0, -1);

    assertCloseTo(
      getQuantity(222, KILO(METRE)),
      equirectangularDistance.distance(pointA, pointB),
      getQuantity(500, METRE)
    );
  }

  private <Q extends Quantity<Q>> void assertCloseTo(
    final Quantity<Q> expected,
    final Quantity<Q> actual,
    final Quantity<Q> delta
  ) {
    assertThat(actual.toSystemUnit().getValue().doubleValue())
      .as("%s within %s of %s", actual, delta, expected)
      .isCloseTo(
        expected.toSystemUnit().getValue().doubleValue(),
        within(delta.toSystemUnit().getValue().doubleValue())
      );
  }

  @Test
  void otherCoordinates() {
    assertCloseTo(
      getQuantity(106, KILO(METRE)),
      equirectangularDistance.distance(
        new Coordinate(-1.256, 51.7522), // Oxford
        new Coordinate(0.1167, 52.2) // Cambridge
      ),
      getQuantity(500, METRE)
    );
  }

  @HegelTest
  void samePointAlwaysZero(final TestCase testCase) {
    assertDistanceToItselfIsZero(
      testCase.draw(doubles().min(-180).max(180), "lon"),
      testCase.draw(doubles().min(-90).max(90), "lat")
    );
  }

  private void assertDistanceToItselfIsZero(
    final double lon,
    final double lat
  ) {
    final Coordinate point = new Coordinate(lon, lat);
    assertThat(
      equirectangularDistance
        .distance(point, point)
        .isEquivalentTo(getQuantity(0, METRE))
    ).isTrue();
  }

  @HegelTest
  void distanceSymmetry(final TestCase testCase) {
    assertDistanceIsSymmetric(
      testCase.draw(doubles().min(-180).max(180), "lon1"),
      testCase.draw(doubles().min(-90).max(90), "lat1"),
      testCase.draw(doubles().min(-180).max(180), "lon2"),
      testCase.draw(doubles().min(-90).max(90), "lat2")
    );
  }

  private void assertDistanceIsSymmetric(
    final double lon1,
    final double lat1,
    final double lon2,
    final double lat2
  ) {
    final Coordinate pointA = new Coordinate(lon1, lat1);
    final Coordinate pointB = new Coordinate(lon2, lat2);

    // Retrieve the underlying java.util.logging.Logger
    final java.util.logging.Logger julLogger =
      LogManager.getLogManager().getLogger(
        EquirectangularDistanceCalculator.class.getName()
      );

    // Save the current log filter and apply a new one that suppresses warnings
    final Filter originalFilter = julLogger.getFilter();
    julLogger.setFilter(
      record ->
        record.getLevel().intValue() >
        java.util.logging.Level.WARNING.intValue()
    );
    try {
      assertThat(
        equirectangularDistance
          .distance(pointA, pointB)
          .isEquivalentTo(equirectangularDistance.distance(pointB, pointA))
      ).isTrue();
    } finally {
      julLogger.setFilter(originalFilter);
    }
  }
}
