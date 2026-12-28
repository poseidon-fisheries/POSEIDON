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

package uk.ac.ox.poseidon.geography.positions;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

/**
 * Knows where each thing of one kind is now on a {@link ModelGrid}: still at a
 * point, or moving along a {@link TimedRoute}. It reads the current time from
 * its {@link Clock} and never gives that time out.
 * <p>
 * A thing is at the end of its route from the instant it is due there, whatever
 * order the events of that instant run in.
 *
 * @param <T> the kind of thing tracked
 */
@RequiredArgsConstructor
public class Positions<T> {

  @NonNull
  private final Clock clock;

  /** The model grid that the held points are on. */
  @Getter
  @NonNull
  private final ModelGrid modelGrid;

  private final LinkedHashMap<T, PositionState> positionStates =
    new LinkedHashMap<>();

  /**
   * Puts {@code thing} still at {@code point}.
   *
   * @param thing the thing to add
   * @param point its starting point on the grid
   * @throws IllegalStateException if {@code thing} is already held
   */
  public void add(final T thing, final Double2D point) {
    checkNotNull(thing, "thing must not be null");
    checkNotNull(point, "point must not be null");
    checkState(
      !positionStates.containsKey(thing),
      "%s is already held.",
      thing
    );
    positionStates.put(thing, new StationaryPosition(point));
  }

  /**
   * Sets {@code thing} moving along {@code timedRoute}. The route must depart
   * at the present time from where {@code thing} is now.
   *
   * @param thing      the thing to move
   * @param timedRoute the route to move along
   * @throws IllegalStateException    if {@code thing} is not held
   * @throws IllegalArgumentException if {@code timedRoute} does not depart at
   *                                  the present time or does not start at
   *                                  {@code thing}'s current position
   */
  public void moveAlong(final T thing, final TimedRoute timedRoute) {
    checkNotNull(thing, "thing must not be null");
    checkNotNull(timedRoute, "timedRoute must not be null");
    final LocalDateTime now = clock.now();
    final Double2D currentPosition = positionOf(checkHeld(thing), now);
    final LocalDateTime departureDateTime = timedRoute.getDepartureDateTime();
    checkArgument(
      departureDateTime.equals(now),
      "Timed route for %s departs at %s, not at the present time %s.",
      thing,
      departureDateTime,
      now
    );
    final Double2D routeStart = timedRoute.getRoute().getPoints().getFirst();
    checkArgument(
      routeStart.equals(currentPosition),
      "Timed route for %s starts at %s, not at its current position %s.",
      thing,
      routeStart,
      currentPosition
    );
    positionStates.put(thing, new MovingPosition(timedRoute));
  }

  /**
   * Takes {@code thing} out of these positions. Does nothing if it is not held.
   *
   * @param thing the thing to remove
   */
  public void remove(final T thing) {
    checkNotNull(thing, "thing must not be null");
    positionStates.remove(thing);
  }

  /**
   * @param thing the thing asked about
   * @return where {@code thing} is now on the grid
   * @throws IllegalStateException if {@code thing} is not held
   */
  public Double2D positionOf(final T thing) {
    checkNotNull(thing, "thing must not be null");
    return positionOf(checkHeld(thing), clock.now());
  }

  /**
   * @param thing the thing asked about
   * @return the direction on the grid (in radians) of the part of the route
   *         {@code thing} is on, or empty when it is still or has arrived
   * @throws IllegalStateException if {@code thing} is not held
   */
  public Optional<Double> directionInRadiansOf(final T thing) {
    checkNotNull(thing, "thing must not be null");
    final PositionState positionState = checkHeld(thing);
    final LocalDateTime now = clock.now();
    return switch (positionState) {
      case final StationaryPosition _ -> Optional.empty();
      case final MovingPosition movingPosition -> movingPosition
        .getTimedRoute()
        .directionInRadiansAt(now);
    };
  }

  /**
   * @return each held thing paired with where it is now, in the order added
   */
  public Stream<Map.Entry<T, Double2D>> stream() {
    final LocalDateTime now = clock.now();
    return positionStates
      .entrySet()
      .stream()
      .map(entry ->
        Map.entry(entry.getKey(), positionOf(entry.getValue(), now))
      )
      .toList()
      .stream();
  }

  private PositionState checkHeld(final T thing) {
    final PositionState positionState = positionStates.get(thing);
    checkState(positionState != null, "%s has no recorded position.", thing);
    return positionState;
  }

  private static Double2D positionOf(
    final PositionState positionState,
    final LocalDateTime now
  ) {
    return switch (positionState) {
      case final StationaryPosition stationaryPosition -> stationaryPosition.getPoint();
      case final MovingPosition movingPosition -> movingPosition
        .getTimedRoute()
        .positionAt(now);
    };
  }

  private sealed interface PositionState {}

  @Value
  private static final class StationaryPosition implements PositionState {

    Double2D point;
  }

  @Value
  private static final class MovingPosition implements PositionState {

    TimedRoute timedRoute;
  }
}
