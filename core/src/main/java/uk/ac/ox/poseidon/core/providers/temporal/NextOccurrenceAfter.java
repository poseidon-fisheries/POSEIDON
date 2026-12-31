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

package uk.ac.ox.poseidon.core.providers.temporal;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A reporter of the next occurrence of one of the given times of day strictly
 * after a reference date-time, read anew on every call: the same day if one of
 * the times is still to come, else the earliest of them on the following day.
 * The reference is asked with the same context and input. It is usually the
 * current date-time, but can be any other, such as when a vessel departed.
 * The occurrence can then already be in the past. Built via
 * {@link Factories#nextOccurrenceAfter}.
 */
public class NextOccurrenceAfter<
  C,
  T
> implements Reporter<C, T, LocalDateTime> {

  private final Reporter<
    ? super C,
    ? super T,
    ? extends LocalDateTime
  > referenceDateTime;
  private final LocalTime[] times;

  /**
   * @param referenceDateTime the date-time the occurrence must be strictly
   *                          after
   * @param times             the times of day, at least one, each with no
   *                          fractional second
   */
  public NextOccurrenceAfter(
    final Reporter<
      ? super C,
      ? super T,
      ? extends LocalDateTime
    > referenceDateTime,
    final LocalTime[] times
  ) {
    checkArgument(times.length > 0, "At least one time of day is required.");
    this.referenceDateTime = checkNotNull(referenceDateTime);
    Arrays.stream(times).forEach(time -> checkWholeSeconds(time));
    this.times = times.clone();
    Arrays.sort(this.times);
  }

  // A loop, not a stream: the stream's overhead showed in profiles.
  @Override
  @SuppressWarnings("checkstyle:ReturnCount")
  public LocalDateTime apply(final C context, final T argument) {
    final LocalDateTime reference = referenceDateTime.apply(context, argument);
    final LocalDate day = reference.toLocalDate();
    final LocalTime timeOfDay = reference.toLocalTime();
    for (final LocalTime time : times) {
      if (time.isAfter(timeOfDay)) {
        return day.atTime(time);
      }
    }
    return day.plusDays(1).atTime(times[0]);
  }
}
