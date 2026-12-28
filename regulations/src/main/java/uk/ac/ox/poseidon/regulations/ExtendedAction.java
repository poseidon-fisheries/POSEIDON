/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.regulations;

import static java.time.ZoneOffset.UTC;

import java.time.Duration;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NonNull;
import org.threeten.extra.Interval;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A convenience base {@link Action} combining {@link TemporalAction} and
 * {@link SpatialAction}, with constructors covering the common ways of
 * specifying its time span (an explicit end, a duration from the start) and
 * location (stationary, or a start/end pair).
 */
@Data
@AllArgsConstructor
public abstract class ExtendedAction<G> implements
  TemporalAction<G>,
  SpatialAction<G> {

  private final G agent;
  private final Interval interval;

  @NonNull
  private final Double2D startPoint;

  @NonNull
  private final Double2D endPoint;

  @NonNull
  private final ModelGrid modelGrid;

  /**
   * A stationary action running from {@code startDateTime} to
   * {@code endDateTime}.
   */
  public ExtendedAction(
    final G agent,
    final LocalDateTime startDateTime,
    final LocalDateTime endDateTime,
    final Double2D point,
    final ModelGrid modelGrid
  ) {
    this(
      agent,
      Interval.of(startDateTime.toInstant(UTC), endDateTime.toInstant(UTC)),
      point,
      point,
      modelGrid
    );
  }

  /**
   * A stationary action of length {@code duration}, starting at
   * {@code startDateTime}.
   */
  public ExtendedAction(
    final G agent,
    final LocalDateTime startDateTime,
    final Duration duration,
    final Double2D point,
    final ModelGrid modelGrid
  ) {
    this(agent, startDateTime, duration, point, point, modelGrid);
  }

  /**
   * An action of length {@code duration}, starting at {@code startDateTime},
   * moving from {@code startPoint} to {@code endPoint}.
   */
  public ExtendedAction(
    final G agent,
    final LocalDateTime startDateTime,
    final Duration duration,
    final Double2D startPoint,
    final Double2D endPoint,
    final ModelGrid modelGrid
  ) {
    this(
      agent,
      Interval.of(startDateTime.toInstant(UTC), duration),
      startPoint,
      endPoint,
      modelGrid
    );
  }

  /** @return this action's length */
  public Duration getDuration() {
    return interval.toDuration();
  }
}
