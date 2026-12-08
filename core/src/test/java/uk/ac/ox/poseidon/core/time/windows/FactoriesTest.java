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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.Factories.condition;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.monthDay;
import static uk.ac.ox.poseidon.core.time.Factories.time;
import static uk.ac.ox.poseidon.core.time.windows.Factories.dailyTimeWindow;
import static uk.ac.ox.poseidon.core.time.windows.Factories.durationUntilTimeWindowOpens;
import static uk.ac.ox.poseidon.core.time.windows.Factories.withinTimeWindow;
import static uk.ac.ox.poseidon.core.time.windows.Factories.yearlyTimeWindow;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.MonthDay;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * The helpers test a date-time against a time window, and ask how long until it
 * opens, using the date-time their reporter gives.
 */
class FactoriesTest {

  private static final LocalDateTime NOON = LocalDateTime.of(2026, 3, 1, 12, 0);

  /** A window that is open until the given date-time, and never again. */
  private static final TimeWindow<Object> ONE_OFF = new TimeWindow<>() {
    @Override
    public boolean isOpenAt(
      final Object context,
      final LocalDateTime dateTime
    ) {
      return dateTime.isBefore(NOON);
    }

    @Override
    public Optional<LocalDateTime> earliestOpenDateTime(
      final Object context,
      final LocalDateTime dateTime
    ) {
      return isOpenAt(context, dateTime)
        ? Optional.of(dateTime)
        : Optional.empty();
    }
  };

  private final ReporterFactory<Scope, Object, Object, LocalDateTime> dateTime =
    globalReporter((context, _) -> NOON);

  private final ReporterFactory<Scope, Object, Integer, LocalDateTime> arrival =
    globalReporter((context, hours) -> NOON.plusHours(hours));

  @Test
  void withinTimeWindowTestsADateTimeUsedAsAPredicateOfACondition() {
    final Reporter<Object, Object, Boolean> noonIsInTheDaytime = resolve(
      condition(
        dateTime,
        withinTimeWindow(dailyTimeWindow(time(6, 0, 0), time(18, 0, 0)))
      ),
      GLOBAL_SCOPE
    ).get();
    final Reporter<Object, Object, Boolean> noonIsInTheNight = resolve(
      condition(
        dateTime,
        withinTimeWindow(dailyTimeWindow(time(20, 0, 0), time(6, 0, 0)))
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(noonIsInTheDaytime.apply(null, null)).isTrue();
    assertThat(noonIsInTheNight.apply(null, null)).isFalse();
  }

  @Test
  void durationUntilTimeWindowOpensTakesAnArrivalTimeMapping() {
    final var night = dailyTimeWindow(time(20, 0, 0), time(6, 0, 0));

    final Reporter<Object, Integer, Duration> fromArrival = resolve(
      durationUntilTimeWindowOpens(arrival, night),
      GLOBAL_SCOPE
    ).get();

    assertThat(fromArrival.apply(null, 0)).isEqualTo(Duration.ofHours(8));
    assertThat(fromArrival.apply(null, 8)).isEqualTo(Duration.ZERO);
    assertThat(fromArrival.apply(null, 17)).isEqualTo(Duration.ZERO);
    assertThat(fromArrival.apply(null, 18)).isEqualTo(Duration.ofHours(14));
  }

  @Test
  void durationUntilTimeWindowOpensNamesTheWindowAndDateTimeWhenItNeverOpens() {
    final Reporter<Object, Object, Duration> fromNoon = resolve(
      durationUntilTimeWindowOpens(dateTime, globally(ONE_OFF)),
      GLOBAL_SCOPE
    ).get();

    assertThatThrownBy(() -> fromNoon.apply(null, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(NOON.toString())
      .hasMessageContaining(ONE_OFF.getClass().getName());
  }

  @Test
  void monthDayBuildsAMonthDayFactoryFromANumberOrAMonth() {
    assertThat(resolve(monthDay(3, 1), GLOBAL_SCOPE).get()).isEqualTo(
      MonthDay.of(Month.MARCH, 1)
    );
    assertThat(
      resolve(monthDay(Month.APRIL, 30), GLOBAL_SCOPE).get()
    ).isEqualTo(MonthDay.of(4, 30));
  }

  @Test
  void yearlyTimeWindowOverFixedDaysWorksWithTheWindowHelpers() {
    final var season = yearlyTimeWindow(
      monthDay(Month.MARCH, 1),
      monthDay(Month.APRIL, 30)
    );
    final ReporterFactory<Scope, Object, Integer, LocalDateTime> docking =
      globalReporter((context, days) -> LocalDateTime.of(2000, 5, 1, 10, 0));

    final Reporter<Object, Object, Boolean> inSeason = resolve(
      condition(dateTime, withinTimeWindow(season)),
      GLOBAL_SCOPE
    ).get();
    final Reporter<Object, Integer, Duration> wait = resolve(
      durationUntilTimeWindowOpens(docking, season),
      GLOBAL_SCOPE
    ).get();

    assertThat(inSeason.apply(null, null)).isTrue();
    assertThat(wait.apply(null, 0)).isEqualTo(
      Duration.between(
        LocalDateTime.of(2000, 5, 1, 10, 0),
        LocalDateTime.of(2001, 3, 1, 0, 0)
      )
    );
  }
}
