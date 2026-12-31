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

import java.time.Duration;
import java.time.LocalDateTime;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A reporter of the time from a start date-time to an end date-time, both asked
 * with the same context and input on every call. The result is negative if
 * the end is before the start. Built via
 * {@link Factories#durationBetween(uk.ac.ox.poseidon.core.ReporterFactory, uk.ac.ox.poseidon.core.ReporterFactory)}
 * in this package.
 */
@RequiredArgsConstructor
public class DurationBetween<C, T> implements Reporter<C, T, Duration> {

  private final @NonNull Reporter<
    ? super C,
    ? super T,
    ? extends LocalDateTime
  > startDateTime;
  private final @NonNull Reporter<
    ? super C,
    ? super T,
    ? extends LocalDateTime
  > endDateTime;

  @Override
  public Duration apply(final C context, final T argument) {
    return Duration.between(
      startDateTime.apply(context, argument),
      endDateTime.apply(context, argument)
    );
  }
}
