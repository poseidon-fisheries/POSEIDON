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

import static java.time.Month.FEBRUARY;
import static java.time.Month.JANUARY;
import static java.time.Month.MARCH;
import static java.time.Month.NOVEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class YearlyTimeWindowTest {

  private static final MonthDay FEB_29 = MonthDay.of(FEBRUARY, 29);

  private static YearlyTimeWindow<Void> window(
    final MonthDay start,
    final MonthDay end
  ) {
    return new YearlyTimeWindow<>((context, _) -> start, (context, _) -> end);
  }

  private static LocalDateTime midnight(
    final int year,
    final int month,
    final int day
  ) {
    return LocalDate.of(year, month, day).atStartOfDay();
  }

  private static LocalDateTime midday(
    final int year,
    final int month,
    final int day
  ) {
    return LocalDate.of(year, month, day).atTime(12, 0);
  }

  @Test
  void isOpenOnBothItsEndsAndClosedJustOutsideThem() {
    final var spring = window(MonthDay.of(MARCH, 1), MonthDay.of(4, 30));

    assertThat(spring.isOpenAt(null, midnight(2000, 3, 1))).isTrue();
    assertThat(spring.isOpenAt(null, midday(2000, 4, 30))).isTrue();
    assertThat(spring.isOpenAt(null, midnight(2000, 2, 29))).isFalse();
    assertThat(spring.isOpenAt(null, midnight(2000, 5, 1))).isFalse();
  }

  @Test
  void isASingleDayWhenItsEndsAreEqual() {
    final var day = window(MonthDay.of(6, 15), MonthDay.of(6, 15));

    assertThat(day.isOpenAt(null, midday(2000, 6, 15))).isTrue();
    assertThat(day.isOpenAt(null, midday(2000, 6, 14))).isFalse();
    assertThat(day.isOpenAt(null, midnight(2000, 6, 16))).isFalse();
  }

  @Test
  void spansTheNewYearWhenItsEndIsBeforeItsStart() {
    final var winter = window(
      MonthDay.of(NOVEMBER, 1),
      MonthDay.of(FEBRUARY, 28)
    );

    assertThat(winter.isOpenAt(null, midnight(2000, 11, 1))).isTrue();
    assertThat(winter.isOpenAt(null, midday(2000, 12, 31))).isTrue();
    assertThat(winter.isOpenAt(null, midnight(2001, 1, 1))).isTrue();
    assertThat(winter.isOpenAt(null, midday(2001, 2, 28))).isTrue();
    assertThat(winter.isOpenAt(null, midnight(2001, 3, 1))).isFalse();
    assertThat(winter.isOpenAt(null, midday(2000, 10, 31))).isFalse();
  }

  @Test
  void opensAtTheSameDateTimeWhenOpen() {
    final var winter = window(
      MonthDay.of(NOVEMBER, 1),
      MonthDay.of(FEBRUARY, 28)
    );

    assertThat(winter.earliestOpenDateTime(null, midday(2000, 12, 5))).contains(
      midday(2000, 12, 5)
    );
  }

  @Test
  void opensOnTheStartDateBeforeItThisYear() {
    final var spring = window(MonthDay.of(MARCH, 1), MonthDay.of(4, 30));

    assertThat(spring.earliestOpenDateTime(null, midday(2000, 1, 10))).contains(
      midnight(2000, 3, 1)
    );
  }

  @Test
  void opensOnNextYearsStartDateAfterIt() {
    final var spring = window(MonthDay.of(MARCH, 1), MonthDay.of(4, 30));

    assertThat(spring.earliestOpenDateTime(null, midday(2000, 5, 1))).contains(
      midnight(2001, 3, 1)
    );
  }

  @Test
  void opensOnThisYearsStartDateWhenSpanningTheNewYearAndClosedBetweenEndAndStart() {
    final var winter = window(
      MonthDay.of(NOVEMBER, 1),
      MonthDay.of(FEBRUARY, 28)
    );

    assertThat(winter.earliestOpenDateTime(null, midday(2000, 3, 15))).contains(
      midnight(2000, 11, 1)
    );
  }

  @Test
  void aStartOnFebruary29OpensOnMarch1InANonLeapYearWithoutWaitingForever() {
    final var window = window(FEB_29, MonthDay.of(3, 10));

    assertThat(window.isOpenAt(null, midnight(2001, 2, 28))).isFalse();
    assertThat(
      window.earliestOpenDateTime(null, midnight(2001, 2, 28))
    ).contains(midnight(2001, 3, 1));
  }

  @Test
  void aStartOnFebruary29AndAnEndOnFebruary28IsOpenAllYear() {
    final var window = window(FEB_29, MonthDay.of(FEBRUARY, 28));

    for (final int year : List.of(2000, 2001)) {
      for (
        LocalDate day = LocalDate.of(year, 1, 1);
        day.getYear() == year;
        day = day.plusDays(1)
      ) {
        assertThat(window.isOpenAt(null, day.atTime(12, 0))).isTrue();
      }
    }
  }

  @Test
  void aWindowOpenOnlyOnFebruary29FindsTheNextLeapDayThatTheCalendarHas() {
    final var leapDay = window(FEB_29, FEB_29);

    assertThat(leapDay.isOpenAt(null, midnight(2096, 2, 29))).isTrue();
    assertThat(leapDay.isOpenAt(null, midnight(2100, 2, 28))).isFalse();
    assertThat(
      leapDay.earliestOpenDateTime(null, midnight(2096, 3, 1))
    ).contains(midnight(2104, 2, 29));
  }

  @Test
  void anEndOnFebruary29MeansTheEndOfFebruary() {
    final var window = window(MonthDay.of(NOVEMBER, 1), FEB_29);

    assertThat(window.isOpenAt(null, midday(2001, 2, 28))).isTrue();
    assertThat(window.isOpenAt(null, midday(2001, 3, 1))).isFalse();
    assertThat(window.isOpenAt(null, midday(2004, 2, 29))).isTrue();
    assertThat(window.isOpenAt(null, midday(2004, 3, 1))).isFalse();
    assertThat(window.earliestOpenDateTime(null, midday(2001, 3, 1))).contains(
      midnight(2001, 11, 1)
    );
    assertThat(window.earliestOpenDateTime(null, midday(2004, 3, 1))).contains(
      midnight(2004, 11, 1)
    );
  }

  private static final List<MonthDay> ENDS = List.of(
    MonthDay.of(JANUARY, 1),
    MonthDay.of(FEBRUARY, 28),
    FEB_29,
    MonthDay.of(MARCH, 1),
    MonthDay.of(12, 31),
    MonthDay.of(7, 15)
  );

  @Test
  void itsTwoAnswersAgreeForEveryPairOfEndsOnEveryDayFrom1999To2105() {
    final LocalDate first = LocalDate.of(1999, 1, 1);
    final LocalDate last = LocalDate.of(2105, 12, 31);
    for (final MonthDay start : ENDS) {
      for (final MonthDay end : ENDS) {
        final var window = window(start, end);
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
          for (final LocalTime time : List.of(
            LocalTime.MIDNIGHT,
            LocalTime.NOON
          )) {
            final LocalDateTime dateTime = day.atTime(time);
            final Optional<LocalDateTime> opening = window.earliestOpenDateTime(
              null,
              dateTime
            );
            final String description = start + " to " + end + " at " + dateTime;

            assertThat(opening).as(description).isPresent();
            if (window.isOpenAt(null, dateTime)) {
              assertThat(opening).as(description).contains(dateTime);
            } else {
              final LocalDateTime next = opening.orElseThrow();
              assertThat(next).as(description).isAfter(dateTime);
              assertThat(next.toLocalTime())
                .as(description)
                .isEqualTo(LocalTime.MIDNIGHT);
              assertThat(window.isOpenAt(null, next)).as(description).isTrue();
              for (
                LocalDate between = day.plusDays(1);
                between.isBefore(next.toLocalDate());
                between = between.plusDays(1)
              ) {
                assertThat(window.isOpenAt(null, between.atStartOfDay()))
                  .as(description + " on " + between)
                  .isFalse();
              }
            }
          }
        }
      }
    }
  }

  @Test
  void readsEachEndOnceInEachCall() {
    final AtomicInteger reads = new AtomicInteger();
    final var alternating = new YearlyTimeWindow<Void>(
      (context, _) ->
        reads.getAndIncrement() % 2 == 0
          ? MonthDay.of(3, 1)
          : MonthDay.of(9, 1),
      (context, _) ->
        reads.getAndIncrement() % 2 == 0
          ? MonthDay.of(4, 1)
          : MonthDay.of(10, 1)
    );

    alternating.isOpenAt(null, midday(2000, 1, 1));
    assertThat(reads).hasValue(2);

    alternating.earliestOpenDateTime(null, midday(2000, 1, 1));
    assertThat(reads).hasValue(4);
  }

  @Test
  void rejectsADateTimeWithAFractionalSecond() {
    final var window = window(MonthDay.of(3, 1), MonthDay.of(4, 30));
    final LocalDateTime fractional = midday(2000, 3, 5).withNano(1);

    assertThatThrownBy(() -> window.isOpenAt(null, fractional)).isInstanceOf(
      IllegalArgumentException.class
    );
    assertThatThrownBy(() ->
      window.earliestOpenDateTime(null, fractional)
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void asksItsReportersWithTheContext() {
    final AtomicReference<Object> seen = new AtomicReference<>();
    final var window = new YearlyTimeWindow<String>(
      (context, _) -> {
        seen.set(context);
        return MonthDay.of(3, 1);
      },
      (context, _) -> MonthDay.of(4, 30)
    );

    window.isOpenAt("vessel", midday(2000, 3, 5));

    assertThat(seen).hasValue("vessel");
  }
}
