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
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkPositive;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import com.google.common.collect.ImmutableList;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import sim.util.Double2D;

/**
 * A {@link Route} together with the time at which each point is reached. It
 * leaves and arrives on a whole second, may reach the points between at any
 * time, and moves at a steady speed along each part. The times at the points
 * between are kept internal, so that model times passed between components stay
 * whole seconds.
 */
@Getter
@EqualsAndHashCode
@ToString
public final class TimedRoute {

  private static final double SECONDS_PER_HOUR = 3600.0;
  private static final long NANOS_PER_SECOND = 1_000_000_000L;

  private final Route route;

  @Getter(AccessLevel.NONE)
  private final ImmutableList<LocalDateTime> dateTimes;

  /**
   * @param route     the route travelled
   * @param dateTimes the time at which each point of {@code route} is reached,
   *                  in non-decreasing order; the first and last must be whole
   *                  seconds
   * @throws IllegalArgumentException if {@code dateTimes} does not match the
   *                                  number of points in {@code route}, if the
   *                                  departure or arrival has a fractional
   *                                  second, or if any time is before the one
   *                                  preceding it
   */
  public TimedRoute(final Route route, final List<LocalDateTime> dateTimes) {
    checkNotNull(route, "route must not be null");
    checkNotNull(dateTimes, "dateTimes must not be null");
    checkArgument(
      dateTimes.size() == route.getPoints().size(),
      "Expected %s date-times for %s points, but got %s.",
      route.getPoints().size(),
      route.getPoints().size(),
      dateTimes.size()
    );
    this.route = route;
    this.dateTimes = ImmutableList.copyOf(dateTimes);
    checkWholeSeconds(this.dateTimes.getFirst());
    checkWholeSeconds(this.dateTimes.getLast());
    for (int i = 1; i < this.dateTimes.size(); i++) {
      final LocalDateTime previousDateTime = this.dateTimes.get(i - 1);
      final LocalDateTime dateTime = this.dateTimes.get(i);
      checkArgument(
        !dateTime.isBefore(previousDateTime),
        "Route times must not decrease, but %s is before %s.",
        dateTime,
        previousDateTime
      );
    }
  }

  /**
   * Computes how long {@code route} takes at a steady {@code speedInKph},
   * rounding the total up once to a whole second. A route with no length takes
   * zero time.
   *
   * @param route      the route to travel
   * @param speedInKph the steady speed in kilometres per hour, strictly
   *                   positive
   * @return the travel duration in whole seconds
   * @throws IllegalArgumentException if {@code speedInKph} is not positive
   */
  public static Duration durationAtSpeed(
    final Route route,
    final double speedInKph
  ) {
    checkNotNull(route, "route must not be null");
    checkPositive(speedInKph, "speedInKph");
    final double totalLengthInKm = route.getTotalLengthInKm();
    return totalLengthInKm == 0.0
      ? Duration.ZERO
      : Duration.ofSeconds(
          (long) Math.ceil((totalLengthInKm / speedInKph) * SECONDS_PER_HOUR)
        );
  }

  /**
   * Builds a {@link TimedRoute} that travels {@code route} at a steady
   * {@code speedInKph}. Its total duration comes from
   * {@link #durationAtSpeed(Route, double)}, and every part is stretched in the
   * same proportion to fill that whole-second total. A route with no length
   * takes no time.
   *
   * @param route             the route to travel
   * @param departureDateTime when the route leaves, on a whole second
   * @param speedInKph        the steady speed in kilometres per hour, strictly
   *                          positive
   * @return the timed route
   * @throws IllegalArgumentException if {@code departureDateTime} has a
   *                                  fractional second or {@code speedInKph} is
   *                                  not positive
   */
  public static TimedRoute atSpeed(
    final Route route,
    final LocalDateTime departureDateTime,
    final double speedInKph
  ) {
    checkNotNull(route, "route must not be null");
    checkNotNull(departureDateTime, "departureDateTime must not be null");
    checkWholeSeconds(departureDateTime);
    final Duration totalDuration = durationAtSpeed(route, speedInKph);
    final ImmutableList<Double> segmentLengthsInKm =
      route.getSegmentLengthsInKm();
    final ImmutableList.Builder<LocalDateTime> pointDateTimes =
      ImmutableList.builderWithExpectedSize(route.getPoints().size());
    pointDateTimes.add(departureDateTime);
    if (totalDuration.isZero()) {
      for (int i = 0; i < segmentLengthsInKm.size(); i++) {
        pointDateTimes.add(departureDateTime);
      }
    } else {
      final double totalLengthInKm = route.getTotalLengthInKm();
      final long totalSeconds = totalDuration.getSeconds();
      final LocalDateTime arrivalDateTime = departureDateTime.plus(
        totalDuration
      );
      double cumulativeLengthInKm = 0.0;
      for (int i = 0; i < segmentLengthsInKm.size() - 1; i++) {
        cumulativeLengthInKm += segmentLengthsInKm.get(i);
        final double offsetSeconds =
          (cumulativeLengthInKm / totalLengthInKm) * totalSeconds;
        pointDateTimes.add(
          plusFractionalSeconds(departureDateTime, offsetSeconds)
        );
      }
      pointDateTimes.add(arrivalDateTime);
    }
    return new TimedRoute(route, pointDateTimes.build());
  }

  /** @return when the route leaves, on a whole second */
  public LocalDateTime getDepartureDateTime() {
    return dateTimes.getFirst();
  }

  /** @return when the route arrives, on a whole second */
  public LocalDateTime getArrivalDateTime() {
    return dateTimes.getLast();
  }

  /**
   * Gives the position along the route at {@code dateTime}. From the arrival
   * instant onwards, returns the end of the route.
   *
   * @param dateTime the moment asked for, no earlier than departure
   * @return the position on the grid at {@code dateTime}
   * @throws IllegalArgumentException if {@code dateTime} is before departure
   */
  public Double2D positionAt(final LocalDateTime dateTime) {
    checkNotBeforeDeparture(dateTime);
    final Double2D position;
    if (!dateTime.isBefore(getArrivalDateTime())) {
      position = route.getPoints().getLast();
    } else {
      final int segmentIndex = segmentIndexAt(dateTime);
      final Double2D start = route.getPoints().get(segmentIndex);
      final Double2D end = route.getPoints().get(segmentIndex + 1);
      final double elapsedSeconds = toFractionalSeconds(
        Duration.between(dateTimes.get(segmentIndex), dateTime)
      );
      final double segmentSeconds = toFractionalSeconds(
        Duration.between(
          dateTimes.get(segmentIndex),
          dateTimes.get(segmentIndex + 1)
        )
      );
      final double fraction = elapsedSeconds / segmentSeconds;
      position = new Double2D(
        start.x + (end.x - start.x) * fraction,
        start.y + (end.y - start.y) * fraction
      );
    }
    return position;
  }

  /**
   * Gives the direction on the grid (in radians, matching
   * {@link Math#atan2(double, double)}) of the part of the route being
   * travelled at {@code dateTime}. Returns empty at or after arrival, or along
   * a zero-length part.
   *
   * @param dateTime the moment asked for, no earlier than departure
   * @return the direction in radians, or empty when not moving
   * @throws IllegalArgumentException if {@code dateTime} is before departure
   */
  public Optional<Double> directionInRadiansAt(final LocalDateTime dateTime) {
    checkNotBeforeDeparture(dateTime);
    final Optional<Double> directionInRadians;
    if (!dateTime.isBefore(getArrivalDateTime())) {
      directionInRadians = Optional.empty();
    } else {
      final int segmentIndex = segmentIndexAt(dateTime);
      final Double2D start = route.getPoints().get(segmentIndex);
      final Double2D end = route.getPoints().get(segmentIndex + 1);
      directionInRadians = start.equals(end)
        ? Optional.empty()
        : Optional.of(Math.atan2(end.y - start.y, end.x - start.x));
    }
    return directionInRadians;
  }

  private void checkNotBeforeDeparture(final LocalDateTime dateTime) {
    checkNotNull(dateTime, "dateTime must not be null");
    checkArgument(
      !dateTime.isBefore(getDepartureDateTime()),
      "%s is before route departure at %s.",
      dateTime,
      getDepartureDateTime()
    );
  }

  private int segmentIndexAt(final LocalDateTime dateTime) {
    int segmentIndex = 0;
    while (
      segmentIndex < dateTimes.size() - 2 &&
      !dateTime.isBefore(dateTimes.get(segmentIndex + 1))
    ) {
      segmentIndex++;
    }
    return segmentIndex;
  }

  private static double toFractionalSeconds(final Duration duration) {
    return (
      duration.getSeconds() + duration.getNano() / (double) NANOS_PER_SECOND
    );
  }

  private static LocalDateTime plusFractionalSeconds(
    final LocalDateTime baseDateTime,
    final double seconds
  ) {
    final long wholeSeconds = (long) Math.floor(seconds);
    final long nanos = Math.round((seconds - wholeSeconds) * NANOS_PER_SECOND);
    return baseDateTime.plusSeconds(wholeSeconds).plusNanos(nanos);
  }
}
