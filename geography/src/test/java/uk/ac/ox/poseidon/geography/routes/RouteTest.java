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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;

final class RouteTest {

  @Test
  void holdsPointsAndSegmentLengthsAndSumsTotalLength() {
    final Double2D a = new Double2D(0, 0);
    final Double2D b = new Double2D(3, 0);
    final Double2D c = new Double2D(3, 4);

    final Route route = new Route(List.of(a, b, c), List.of(3.5, 4.25));

    assertThat(route.getPoints()).containsExactly(a, b, c);
    assertThat(route.getSegmentLengthsInKm()).containsExactly(3.5, 4.25);
    assertThat(route.getTotalLengthInKm()).isEqualTo(7.75);
  }

  @Test
  void singlePointRouteHasZeroLength() {
    final Double2D point = new Double2D(1.5, 2.5);

    final Route route = new Route(List.of(point), List.of());

    assertThat(route.getPoints()).containsExactly(point);
    assertThat(route.getSegmentLengthsInKm()).isEmpty();
    assertThat(route.getTotalLengthInKm()).isEqualTo(0.0);
  }

  @Test
  void rejectsEmptyPoints() {
    assertThatThrownBy(() -> new Route(List.of(), List.of()))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("at least one point");
  }

  @Test
  void rejectsMismatchedSegmentCount() {
    assertThatThrownBy(() ->
      new Route(
        List.of(new Double2D(0, 0), new Double2D(1, 0), new Double2D(2, 0)),
        List.of(1.0)
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Expected 2 segment lengths for 3 points");
  }

  @Test
  void rejectsNegativeAndNonFiniteSegmentLengths() {
    final List<Double2D> points = List.of(
      new Double2D(0, 0),
      new Double2D(1, 0)
    );

    assertThatThrownBy(() -> new Route(points, List.of(-0.1)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("finite and non-negative");
    assertThatThrownBy(() -> new Route(points, List.of(Double.NaN)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("finite and non-negative");
    assertThatThrownBy(() ->
      new Route(points, List.of(Double.POSITIVE_INFINITY))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("finite and non-negative");
  }
}
