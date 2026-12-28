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
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;

final class TimedRouteTest {

  private static final LocalDateTime DEPARTURE = LocalDateTime.of(
    2026,
    1,
    1,
    12,
    0,
    0
  );

  @Test
  void durationAtSpeedRoundsUpOnceToWholeSeconds() {
    // 10 km at 36 km/h is 1000 s; 10.001 km is 1000.1 s -> 1001 s.
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(1, 0), new Double2D(2, 0)),
      List.of(5.0005, 5.0005)
    );

    assertThat(TimedRoute.durationAtSpeed(route, 36.0)).isEqualTo(
      Duration.ofSeconds(1001)
    );
  }

  @Test
  void zeroLengthRouteTakesNoTime() {
    final Double2D point = new Double2D(2, 3);
    final Route singlePoint = new Route(List.of(point), List.of());

    assertThat(TimedRoute.durationAtSpeed(singlePoint, 10.0)).isEqualTo(
      Duration.ZERO
    );
    final TimedRoute timedRoute = TimedRoute.atSpeed(
      singlePoint,
      DEPARTURE,
      10.0
    );
    assertThat(timedRoute.getDepartureDateTime()).isEqualTo(DEPARTURE);
    assertThat(timedRoute.getArrivalDateTime()).isEqualTo(DEPARTURE);
    assertThat(timedRoute.positionAt(DEPARTURE)).isEqualTo(point);
    assertThat(timedRoute.directionInRadiansAt(DEPARTURE)).isEmpty();
  }

  @Test
  void zeroLengthMultiPointRouteTakesNoTime() {
    final Double2D point = new Double2D(2, 3);
    final Route zeroLength = new Route(List.of(point, point), List.of(0.0));

    final TimedRoute timedRoute = TimedRoute.atSpeed(
      zeroLength,
      DEPARTURE,
      10.0
    );

    assertThat(timedRoute.getDepartureDateTime()).isEqualTo(DEPARTURE);
    assertThat(timedRoute.getArrivalDateTime()).isEqualTo(DEPARTURE);
    assertThat(timedRoute.positionAt(DEPARTURE)).isEqualTo(point);
    assertThat(timedRoute.directionInRadiansAt(DEPARTURE)).isEmpty();
  }

  @Test
  void atSpeedStretchesAllPartsInSameProportion() {
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(10, 0), new Double2D(10, 10)),
      List.of(1.0, 3.0)
    );
    // 4 km at 3500 km/h -> 4 / 3500 * 3600 = 4.114... s -> rounded up to 5 s.
    // First part is 1/4 of length -> 1.25 s; second part is 3/4 -> 3.75 s.
    final TimedRoute timedRoute = TimedRoute.atSpeed(route, DEPARTURE, 3500.0);

    assertThat(timedRoute.getRoute()).isSameAs(route);
    assertThat(timedRoute.getDepartureDateTime()).isEqualTo(DEPARTURE);
    assertThat(timedRoute.getArrivalDateTime()).isEqualTo(
      DEPARTURE.plusSeconds(5)
    );
    // At 1.25 s, it is exactly at the bend (10, 0).
    final Double2D atBend = timedRoute.positionAt(
      DEPARTURE.plusSeconds(1).plusNanos(250_000_000)
    );
    assertThat(atBend.x).isCloseTo(10.0, within(1e-9));
    assertThat(atBend.y).isCloseTo(0.0, within(1e-9));
    // Halfway along the first part (0.625 s).
    final Double2D firstHalf = timedRoute.positionAt(
      DEPARTURE.plusNanos(625_000_000)
    );
    assertThat(firstHalf.x).isCloseTo(5.0, within(1e-9));
    assertThat(firstHalf.y).isCloseTo(0.0, within(1e-9));
    assertThat(timedRoute.directionInRadiansAt(DEPARTURE)).contains(0.0);
    // Halfway along the second part (1.25 + 1.875 = 3.125 s).
    final Double2D secondHalf = timedRoute.positionAt(
      DEPARTURE.plusSeconds(3).plusNanos(125_000_000)
    );
    assertThat(secondHalf.x).isCloseTo(10.0, within(1e-9));
    assertThat(secondHalf.y).isCloseTo(5.0, within(1e-9));
    assertThat(
      timedRoute.directionInRadiansAt(DEPARTURE.plusSeconds(2))
    ).hasValueSatisfying(angle ->
      assertThat(angle).isCloseTo(Math.PI / 2, within(1e-9))
    );
    assertThat(timedRoute.positionAt(DEPARTURE.plusSeconds(5))).isEqualTo(
      new Double2D(10, 10)
    );
    assertThat(timedRoute.positionAt(DEPARTURE.plusSeconds(10))).isEqualTo(
      new Double2D(10, 10)
    );
    assertThat(
      timedRoute.directionInRadiansAt(DEPARTURE.plusSeconds(5))
    ).isEmpty();
  }

  @Test
  void acceptsIntermediateTimeWithFractionalSeconds() {
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(10, 0), new Double2D(20, 0)),
      List.of(1.0, 1.0)
    );
    final TimedRoute timedRoute = new TimedRoute(
      route,
      List.of(
        DEPARTURE,
        DEPARTURE.plusSeconds(1).plusNanos(500_000_000),
        DEPARTURE.plusSeconds(4)
      )
    );

    assertThat(timedRoute.positionAt(DEPARTURE.plusSeconds(1)).x).isCloseTo(
      10.0 * (1.0 / 1.5),
      within(1e-9)
    );
    assertThat(timedRoute.positionAt(DEPARTURE.plusSeconds(2)).x).isCloseTo(
      10.0 + 10.0 * (0.5 / 2.5),
      within(1e-9)
    );
  }

  @Test
  void rejectsFractionalSecondsAtDepartureOrArrival() {
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(1, 0)),
      List.of(1.0)
    );

    assertThatThrownBy(() ->
      new TimedRoute(
        route,
        List.of(DEPARTURE.plusNanos(1), DEPARTURE.plusSeconds(10))
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("fractional second");
    assertThatThrownBy(() ->
      new TimedRoute(
        route,
        List.of(DEPARTURE, DEPARTURE.plusSeconds(10).plusNanos(1))
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("fractional second");
    assertThatThrownBy(() ->
      TimedRoute.atSpeed(route, DEPARTURE.plusNanos(1), 10.0)
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("fractional second");
  }

  @Test
  void rejectsDecreasingTimesAndNonPositiveSpeedAndTimeBeforeDeparture() {
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(1, 0)),
      List.of(1.0)
    );
    final TimedRoute timedRoute = TimedRoute.atSpeed(route, DEPARTURE, 36.0);

    assertThatThrownBy(() ->
      new TimedRoute(route, List.of(DEPARTURE.plusSeconds(5), DEPARTURE))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("must not decrease");
    assertThatThrownBy(() -> TimedRoute.durationAtSpeed(route, 0.0))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("positive");
    assertThatThrownBy(() -> timedRoute.positionAt(DEPARTURE.minusSeconds(1)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("before route departure");
    assertThatThrownBy(() ->
      timedRoute.directionInRadiansAt(DEPARTURE.minusSeconds(1))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("before route departure");
  }

  @Test
  void stationarySegmentWithDurationReportsEmptyDirection() {
    final Double2D point = new Double2D(1, 1);
    final Route route = new Route(List.of(point, point), List.of(0.0));
    final TimedRoute timedRoute = new TimedRoute(
      route,
      List.of(DEPARTURE, DEPARTURE.plusSeconds(10))
    );

    assertThat(timedRoute.positionAt(DEPARTURE.plusSeconds(5))).isEqualTo(
      point
    );
    assertThat(
      timedRoute.directionInRadiansAt(DEPARTURE.plusSeconds(5))
    ).isEmpty();
  }

  @Test
  void skipsZeroDurationSegmentsWhenInterpolating() {
    final Route route = new Route(
      List.of(new Double2D(0, 0), new Double2D(0, 0), new Double2D(10, 0)),
      List.of(0.0, 1.0)
    );
    final TimedRoute timedRoute = new TimedRoute(
      route,
      List.of(DEPARTURE, DEPARTURE, DEPARTURE.plusSeconds(10))
    );

    assertThat(timedRoute.positionAt(DEPARTURE)).isEqualTo(new Double2D(0, 0));
    assertThat(timedRoute.directionInRadiansAt(DEPARTURE)).contains(0.0);
  }
}
