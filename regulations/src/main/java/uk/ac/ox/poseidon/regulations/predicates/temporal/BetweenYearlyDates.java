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

package uk.ac.ox.poseidon.regulations.predicates.temporal;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.time.windows.YearlyTimeWindow;
import uk.ac.ox.poseidon.regulations.TemporalAction;

/**
 * Predicate matching temporal actions with at least one day, from their start
 * date to their end date, both included, in an inclusive {@code [start, end]}
 * range of {@link MonthDay}s that repeats every calendar year. An action that
 * covers a whole range therefore matches, whatever years it starts and ends
 * in. A range where {@code end} is before {@code start} (e.g. November 1 to
 * February 28) is treated as spanning the year boundary rather than empty.
 * <p>
 * The range is a {@link YearlyTimeWindow}, which says what a start or an end on
 * 29 February means in a year without one.
 */
@Getter
@ToString
@EqualsAndHashCode
public class BetweenYearlyDates
  implements Reporter<Object, TemporalAction<?>, Boolean>
{

  @NonNull
  private final MonthDay start;

  @NonNull
  private final MonthDay end;

  @Getter(AccessLevel.NONE)
  @ToString.Exclude
  @EqualsAndHashCode.Exclude
  private final YearlyTimeWindow<Object> yearlyTimeWindow;

  /**
   * @param start the inclusive start of the range; {@code end} before
   *              {@code start} makes the range year-spanning rather than
   *              invalid
   * @param end   the inclusive end of the range
   */
  public BetweenYearlyDates(final MonthDay start, final MonthDay end) {
    this.start = checkNotNull(start);
    this.end = checkNotNull(end);
    this.yearlyTimeWindow = new YearlyTimeWindow<>(
      (_, _) -> start,
      (_, _) -> end
    );
  }

  @Override
  public Boolean apply(final Object context, final TemporalAction<?> action) {
    checkArgument(!action.getStartDateTime().isAfter(action.getEndDateTime()));
    final LocalDate firstDay = action.getStartDateTime().toLocalDate();
    final LocalDate lastDay = action.getEndDateTime().toLocalDate();
    return yearlyTimeWindow
      .earliestOpenDateTime(context, firstDay.atStartOfDay())
      .map(LocalDateTime::toLocalDate)
      .filter(firstDayInRange -> !firstDayInRange.isAfter(lastDay))
      .isPresent();
  }
}
