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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.MonthDay;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.regulations.ExtendedAction;
import uk.ac.ox.poseidon.regulations.TemporalAction;

class BetweenYearlyDatesTest {

  @Test
  void testActionStartsAndEndsOnExactStartDate() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 1, 0, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 1, 23, 59)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionSpansMoreThanAYear() {
    final MonthDay beginning = MonthDay.of(Month.JANUARY, 1);
    final MonthDay end = MonthDay.of(Month.DECEMBER, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2022, 6, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2024, 7, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionStartsAndEndsOnExactEndDate() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 7, 31, 0, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 7, 31, 23, 59)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionSpansEntireYear() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.MARCH, 1);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2022, 1, 1, 0, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2022, 12, 31, 23, 59)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionFullyOverlapsRange() {
    final MonthDay beginning = MonthDay.of(Month.APRIL, 1);
    final MonthDay end = MonthDay.of(Month.JUNE, 30);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 3, 25, 0, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 7, 2, 23, 59)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionStartsAtYearBoundaryForYearSpanningRange() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.FEBRUARY, 28);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 12, 31, 0, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2024, 1, 1, 0, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionStartsAndEndsSameDayInsideRange() {
    final MonthDay beginning = MonthDay.of(Month.MARCH, 15);
    final MonthDay end = MonthDay.of(Month.APRIL, 10);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 3, 20, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 3, 20, 20, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionWithinNonYearSpanningRange() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 7, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionOutsideNonYearSpanningRange() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 5, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 5, 20, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isFalse();
  }

  @Test
  void testActionWithinYearSpanningRange() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.FEBRUARY, 28);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 11, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 12, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testActionOutsideYearSpanningRange() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.FEBRUARY, 28);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 7, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 8, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isFalse();
  }

  @Test
  void testActionSpanningAcrossYearBoundaryWithinRange() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.FEBRUARY, 28);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 12, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2024, 1, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testZeroDurationActionInsideRangeMatches() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 12, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 12, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isTrue();
  }

  @Test
  void testZeroDurationActionOutsideRangeDoesNotMatch() {
    final MonthDay beginning = MonthDay.of(Month.JUNE, 1);
    final MonthDay end = MonthDay.of(Month.JULY, 31);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 5, 15, 12, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 5, 15, 12, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isFalse();
  }

  @Test
  void testActionSpanningAcrossYearBoundaryOutsideRange() {
    final MonthDay beginning = MonthDay.of(Month.NOVEMBER, 1);
    final MonthDay end = MonthDay.of(Month.FEBRUARY, 28);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(beginning, end);

    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 10, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 9, 15, 10, 0)
    );

    assertThat(predicate.apply(null, extendedAction)).isFalse();
  }

  /** An action from midday on the first day to midday on the last. */
  private static TemporalAction<?> action(
    final LocalDate firstDay,
    final LocalDate lastDay
  ) {
    return new ExtendedAction<>(
      null,
      firstDay.atTime(12, 0),
      lastDay.atTime(12, 0),
      new Double2D(0.5, 0.5),
      ModelGrid.create(1, 1, new Envelope(0, 1, 0, 1))
    ) {};
  }

  @Test
  void matchesAnActionCoveringADecemberRangeAndEndingInTheNewYear() {
    final BetweenYearlyDates predicate = new BetweenYearlyDates(
      MonthDay.of(Month.DECEMBER, 1),
      MonthDay.of(Month.DECEMBER, 20)
    );

    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2022, 11, 25), LocalDate.of(2023, 1, 5))
      )
    ).isTrue();
  }

  @Test
  void matchesAnActionStartingInTheOldYearAndCoveringAJanuaryRange() {
    final BetweenYearlyDates predicate = new BetweenYearlyDates(
      MonthDay.of(Month.JANUARY, 10),
      MonthDay.of(Month.JANUARY, 20)
    );

    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2022, 12, 15), LocalDate.of(2023, 2, 5))
      )
    ).isTrue();
  }

  @Test
  void matchesAnActionLongerThanAYearThatEndsBeforeTheRangeComesBack() {
    final BetweenYearlyDates predicate = new BetweenYearlyDates(
      MonthDay.of(Month.DECEMBER, 20),
      MonthDay.of(Month.DECEMBER, 31)
    );

    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2022, 1, 5), LocalDate.of(2023, 12, 10))
      )
    ).isTrue();
  }

  @Test
  void aRangeOfOnlyFebruary29DoesNotExistInOtherYears() {
    final MonthDay february29 = MonthDay.of(Month.FEBRUARY, 29);
    final BetweenYearlyDates predicate = new BetweenYearlyDates(
      february29,
      february29
    );

    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2023, 2, 20), LocalDate.of(2023, 3, 10))
      )
    ).isFalse();
    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2021, 12, 25), LocalDate.of(2023, 1, 5))
      )
    ).isFalse();
    assertThat(
      predicate.apply(
        null,
        action(LocalDate.of(2024, 2, 20), LocalDate.of(2024, 3, 10))
      )
    ).isTrue();
  }

  /**
   * Compares the predicate with a search of the action's days, for actions of
   * up to four years that start and end around the ends of the ranges.
   */
  @Test
  void matchesExactlyTheActionsWithADayInTheRange() {
    final List<MonthDay> monthDays = List.of(
      MonthDay.of(Month.JANUARY, 1),
      MonthDay.of(Month.FEBRUARY, 28),
      MonthDay.of(Month.FEBRUARY, 29),
      MonthDay.of(Month.MARCH, 1),
      MonthDay.of(Month.JULY, 15),
      MonthDay.of(Month.DECEMBER, 31)
    );
    final List<LocalDate> days = IntStream.rangeClosed(2022, 2025)
      .boxed()
      .flatMap(year -> monthDays.stream().map(day -> day.atYear(year)))
      .flatMap(day -> Stream.of(day.minusDays(1), day, day.plusDays(1)))
      .distinct()
      .toList();

    for (final MonthDay start : monthDays) {
      for (final MonthDay end : monthDays) {
        final BetweenYearlyDates predicate = new BetweenYearlyDates(start, end);
        for (final LocalDate firstDay : days) {
          for (final LocalDate lastDay : days) {
            if (!lastDay.isBefore(firstDay)) {
              assertThat(predicate.apply(null, action(firstDay, lastDay)))
                .as("%s to %s in %s to %s", firstDay, lastDay, start, end)
                .isEqualTo(
                  firstDay
                    .datesUntil(lastDay.plusDays(1))
                    .anyMatch(day -> isInRange(day, start, end))
                );
            }
          }
        }
      }
    }
  }

  private static boolean isInRange(
    final LocalDate day,
    final MonthDay start,
    final MonthDay end
  ) {
    final boolean isFromStart = MonthDay.from(day).compareTo(start) >= 0;
    final boolean isUntilEnd = MonthDay.from(day).compareTo(end) <= 0;
    return start.compareTo(end) <= 0
      ? isFromStart && isUntilEnd
      : isFromStart || isUntilEnd;
  }

  @Test
  void refusesAnActionThatEndsBeforeItStarts() {
    final BetweenYearlyDates predicate = new BetweenYearlyDates(
      MonthDay.of(Month.JUNE, 1),
      MonthDay.of(Month.JULY, 31)
    );
    final ExtendedAction<?> extendedAction = Mockito.mock(ExtendedAction.class);
    Mockito.when(extendedAction.getStartDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 12, 0)
    );
    Mockito.when(extendedAction.getEndDateTime()).thenReturn(
      LocalDateTime.of(2023, 6, 15, 11, 0)
    );

    assertThatThrownBy(() ->
      predicate.apply(null, extendedAction)
    ).isInstanceOf(IllegalArgumentException.class);
  }
}
