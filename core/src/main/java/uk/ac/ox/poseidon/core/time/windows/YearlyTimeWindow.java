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

package uk.ac.ox.poseidon.core.time.windows;

import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.util.Optional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A {@link TimeWindow} that comes back every year between a start and an end
 * day of the year. It counts whole days, and both ends are inclusive, so a
 * start equal to the end is a single day. If the end is before the start, the
 * window spans the new year: it is open from the start until 31 December and
 * from 1 January until the end. It is only asked about the date of a
 * date-time, and when it opens, it opens at midnight. It always opens again
 * within eight years, and within a year unless it is open only on 29 February.
 *
 * <p>
 * A day is open when its month-day lies between the ends, compared as
 * {@link MonthDay}s; no end is converted to a date to decide that. An end of
 * 29 February therefore means the end of February, and a start of 29 February
 * means 1 March in a year with no 29 February. The next opening follows the
 * same rule: a candidate opening is accepted only if the window is open on it,
 * so a window open only on 29 February opens again on the next 29 February that
 * the calendar has.
 *
 * <p>
 * Both ends come from reporters, asked with the context given on every query,
 * even when asked about a later date-time. For a future date-time, this is an
 * approximation: if the ends change between now and then, the answer uses the
 * ends as they are now. Each query asks each reporter once, so a reporter that
 * changes between queries cannot make the two answers disagree. A date-time
 * with a fractional second is rejected.
 *
 * @param <C> the type of the context
 */
@RequiredArgsConstructor
public class YearlyTimeWindow<C> implements TimeWindow<C> {

  /**
   * More years than the longest gap between two 29 Februaries, which is eight
   * (2096 to 2104).
   */
  private static final int MAX_YEARS_TO_NEXT_OPENING = 9;

  private final @NonNull Reporter<
    ? super C,
    ? super Void,
    ? extends MonthDay
  > startDay;
  private final @NonNull Reporter<
    ? super C,
    ? super Void,
    ? extends MonthDay
  > endDay;

  @Override
  public boolean isOpenAt(final C context, final LocalDateTime dateTime) {
    return isOpen(
      startDay.apply(context, null),
      endDay.apply(context, null),
      checkWholeSeconds(dateTime).toLocalDate()
    );
  }

  private static boolean isOpen(
    final MonthDay start,
    final MonthDay end,
    final LocalDate date
  ) {
    final MonthDay day = MonthDay.from(date);
    return start.isAfter(end)
      ? !day.isBefore(start) || !day.isAfter(end)
      : !day.isBefore(start) && !day.isAfter(end);
  }

  @Override
  public Optional<LocalDateTime> earliestOpenDateTime(
    final C context,
    final LocalDateTime dateTime
  ) {
    final MonthDay start = startDay.apply(context, null);
    final MonthDay end = endDay.apply(context, null);
    final LocalDate date = checkWholeSeconds(dateTime).toLocalDate();
    final LocalDateTime earliest;
    if (isOpen(start, end, date)) {
      earliest = dateTime;
    } else {
      earliest = nextOpeningAfter(start, end, date).atStartOfDay();
    }
    return Optional.of(earliest);
  }

  private static LocalDate nextOpeningAfter(
    final MonthDay start,
    final MonthDay end,
    final LocalDate date
  ) {
    for (
      int year = date.getYear();
      year < date.getYear() + MAX_YEARS_TO_NEXT_OPENING;
      year++
    ) {
      final LocalDate candidate = startIn(start, year);
      if (candidate.isAfter(date) && isOpen(start, end, candidate)) {
        return candidate;
      }
    }
    throw new IllegalStateException(
      "No opening within %d years of %s for a window from %s to %s.".formatted(
        MAX_YEARS_TO_NEXT_OPENING,
        date,
        start,
        end
      )
    );
  }

  /** The start in the given year, which is 1 March when it is 29 February. */
  private static LocalDate startIn(final MonthDay start, final int year) {
    final LocalDate date = start.atYear(year);
    return start.getDayOfMonth() == date.getDayOfMonth()
      ? date
      : date.plusDays(1);
  }
}
