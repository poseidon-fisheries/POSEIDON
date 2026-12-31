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

package uk.ac.ox.poseidon.core.providers.temporal;

import static uk.ac.ox.poseidon.core.Factories.clock;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import com.google.common.collect.ImmutableList;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAmount;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.time.DurationFactory;
import uk.ac.ox.poseidon.core.time.PeriodFactory;

/**
 * Factories for reporters that read the simulation's clock, and for the
 * temporal arithmetic over date-times.
 */
@SuppressWarnings({ "varargs", "overloads" })
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link DerivedLevelFactory} for a {@link Now}: the present
   *         date-time
   * @see Now
   */
  public static NowFactory now() {
    return new NowFactory(clock());
  }

  /**
   * Asks for the date-time with the same context and input.
   *
   * @param dateTime the date-time to take the date of
   * @return a {@link DerivedLevelFactory} for a {@link DateOf}
   * @see DateOf
   */
  public static <C, T> DateOfFactory<C, T> dateOf(
    final ReporterFactory<? super C, ? super T, LocalDateTime> dateTime
  ) {
    return new DateOfFactory<>(dateTime);
  }

  /**
   * Asks for the date-time with the same context and input.
   *
   * @param dateTime the date-time to take the year of
   * @return a {@link DerivedLevelFactory} for a {@link YearOf}
   * @see YearOf
   */
  public static <C, T> YearOfFactory<C, T> yearOf(
    final ReporterFactory<? super C, ? super T, LocalDateTime> dateTime
  ) {
    return new YearOfFactory<>(dateTime);
  }

  /**
   * Asks for the date-time with the same context and input.
   *
   * @param dateTime the date-time to take the time of day of
   * @return a {@link DerivedLevelFactory} for a {@link TimeOfDayOf}
   * @see TimeOfDayOf
   */
  public static <C, T> TimeOfDayOfFactory<C, T> timeOfDayOf(
    final ReporterFactory<? super C, ? super T, LocalDateTime> dateTime
  ) {
    return new TimeOfDayOfFactory<>(dateTime);
  }

  /**
   * Asks for the date-time with the same context and input.
   *
   * @param dateTime the date-time to take the day of the week of
   * @return a {@link DerivedLevelFactory} for a {@link DayOfWeekOf}
   * @see DayOfWeekOf
   */
  public static <C, T> DayOfWeekOfFactory<C, T> dayOfWeekOf(
    final ReporterFactory<? super C, ? super T, LocalDateTime> dateTime
  ) {
    return new DayOfWeekOfFactory<>(dateTime);
  }

  /** @return the date of {@link #now()} */
  public static DateOfFactory<Object, Object> today() {
    return dateOf(now());
  }

  /** @return the year of {@link #now()} */
  public static YearOfFactory<Object, Object> thisYear() {
    return yearOf(now());
  }

  /** @return the time of day of {@link #now()} */
  public static TimeOfDayOfFactory<Object, Object> timeOfDay() {
    return timeOfDayOf(now());
  }

  /** @return the day of the week of {@link #now()} */
  public static DayOfWeekOfFactory<Object, Object> dayOfWeek() {
    return dayOfWeekOf(now());
  }

  /**
   * Asks for the reference date-time with the same context and input.
   *
   * @param referenceDateTime the date-time the occurrence must be
   *                          strictly after
   * @param times             the times of day
   * @return a {@link DerivedLevelFactory} for a
   *         {@link NextOccurrenceAfter} of the given times strictly after
   *         the reference
   * @see NextOccurrenceAfter
   */
  @SafeVarargs
  public static <C, T> NextOccurrenceAfterFactory<C, T> nextOccurrenceAfter(
    final ReporterFactory<
      ? super C,
      ? super T,
      LocalDateTime
    > referenceDateTime,
    final Factory<? super SimulationScope, ? extends LocalTime>... times
  ) {
    return new NextOccurrenceAfterFactory<>(
      referenceDateTime,
      ImmutableList.copyOf(times)
    );
  }

  /**
   * Asks for each date-time with the same context and input.
   *
   * @param startDateTime the date-time to count from
   * @param endDateTime   the date-time to count to; the result is negative once
   *                      it is before the start
   * @return a {@link DerivedLevelFactory} for a
   *         {@link DurationBetween}
   * @see DurationBetween
   */
  public static <C, T> DurationBetweenFactory<C, T> durationBetween(
    final ReporterFactory<? super C, ? super T, LocalDateTime> startDateTime,
    final ReporterFactory<? super C, ? super T, LocalDateTime> endDateTime
  ) {
    return new DurationBetweenFactory<>(startDateTime, endDateTime);
  }

  /**
   * @param referenceDateTime the date-time to add to
   * @param amountToAdd       the amount to add
   * @return a {@link DerivedLevelFactory} for a {@link DateTimeAfter}
   * @see DateTimeAfter
   */
  public static <C, T> DateTimeAfterFactory<C, T> dateTimeAfter(
    final ReporterFactory<
      ? super C,
      ? super T,
      ? extends LocalDateTime
    > referenceDateTime,
    final ReporterFactory<
      ? super C,
      ? super T,
      ? extends TemporalAmount
    > amountToAdd
  ) {
    return new DateTimeAfterFactory<>(referenceDateTime, amountToAdd);
  }

  /**
   * @param referenceDateTime the date-time to add to
   * @param amountToAdd       the fixed duration to add
   * @return a {@link DerivedLevelFactory} for a {@link DateTimeAfter}
   * @see DateTimeAfter
   */
  public static <C, T> DateTimeAfterFactory<C, T> dateTimeAfter(
    final ReporterFactory<
      ? super C,
      ? super T,
      ? extends LocalDateTime
    > referenceDateTime,
    final DurationFactory amountToAdd
  ) {
    return dateTimeAfter(referenceDateTime, constant(amountToAdd));
  }

  /**
   * @param referenceDateTime the date-time to add to
   * @param amountToAdd       the fixed period to add
   * @return a {@link DerivedLevelFactory} for a {@link DateTimeAfter}
   * @see DateTimeAfter
   */
  public static <C, T> DateTimeAfterFactory<C, T> dateTimeAfter(
    final ReporterFactory<
      ? super C,
      ? super T,
      ? extends LocalDateTime
    > referenceDateTime,
    final PeriodFactory amountToAdd
  ) {
    return dateTimeAfter(referenceDateTime, constant(amountToAdd));
  }

  /**
   * Asks its reporters with the same context and input.
   *
   * @param referenceDateTime the date-time to subtract from
   * @param amountToSubtract  the amount to subtract
   * @return a {@link DerivedLevelFactory} for a
   *         {@link DateTimeBefore}
   * @see DateTimeBefore
   */
  public static <C, T> DateTimeBeforeFactory<C, T> dateTimeBefore(
    final ReporterFactory<
      ? super C,
      ? super T,
      LocalDateTime
    > referenceDateTime,
    final ReporterFactory<
      ? super C,
      ? super T,
      ? extends TemporalAmount
    > amountToSubtract
  ) {
    return new DateTimeBeforeFactory<>(referenceDateTime, amountToSubtract);
  }

  /**
   * Asks for the reference date-time with the same context and input.
   *
   * @param referenceDateTime the date-time to subtract from
   * @param amountToSubtract  the amount to subtract
   * @return a {@link DerivedLevelFactory} for a
   *         {@link DateTimeBefore} over a constant amount
   * @see DateTimeBefore
   */
  public static <C, T> DateTimeBeforeFactory<C, T> dateTimeBefore(
    final ReporterFactory<
      ? super C,
      ? super T,
      LocalDateTime
    > referenceDateTime,
    final DurationFactory amountToSubtract
  ) {
    return dateTimeBefore(referenceDateTime, constant(amountToSubtract));
  }

  /**
   * Asks for the reference date-time with the same context and input.
   *
   * @param referenceDateTime the date-time to subtract from
   * @param amountToSubtract  the amount to subtract
   * @return a {@link DerivedLevelFactory} for a
   *         {@link DateTimeBefore} over a constant amount
   * @see DateTimeBefore
   */
  public static <C, T> DateTimeBeforeFactory<C, T> dateTimeBefore(
    final ReporterFactory<
      ? super C,
      ? super T,
      LocalDateTime
    > referenceDateTime,
    final PeriodFactory amountToSubtract
  ) {
    return dateTimeBefore(referenceDateTime, constant(amountToSubtract));
  }
}
