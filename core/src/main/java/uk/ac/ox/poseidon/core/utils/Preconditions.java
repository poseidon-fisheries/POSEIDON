/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

package uk.ac.ox.poseidon.core.utils;

import static com.google.common.base.Preconditions.checkArgument;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Argument-validation helpers, on top of Guava's {@code Preconditions}, for
 * common numeric checks and for whole-second temporal values, the precision of
 * model time.
 */
public final class Preconditions {

  private Preconditions() {}

  /**
   * @param value the value to check, must be in {@code [0, 1]}
   * @param name  the name used in the exception message if the check fails
   * @return {@code value}, unchanged
   */
  public static double checkUnitRange(final double value, final String name) {
    checkArgument(
      value >= 0 && value <= 1,
      "%s must be between 0 and 1 but was %s",
      name,
      value
    );
    return value;
  }

  /**
   * @param value the value to check, must be non-negative
   * @param name  the name used in the exception message if the check fails
   * @return {@code value}, unchanged
   */
  public static int checkNonNegative(final int value, final String name) {
    checkArgument(
      value >= 0,
      "%s must be not be negative but was %s",
      name,
      value
    );
    return value;
  }

  /**
   * @param value the value to check, must be non-negative
   * @param name  the name used in the exception message if the check fails
   * @return {@code value}, unchanged
   */
  public static double checkNonNegative(final double value, final String name) {
    checkArgument(
      value >= 0,
      "%s must be not be negative but was %s",
      name,
      value
    );
    return value;
  }

  /**
   * @param value the value to check, must be strictly positive
   * @param name  the name used in the exception message if the check fails
   * @return {@code value}, unchanged
   */
  public static double checkPositive(final double value, final String name) {
    checkArgument(value > 0, "%s must be positive but was %s", name, value);
    return value;
  }

  /**
   * @param duration the duration to check, with no fractional second
   * @return {@code duration}, unchanged
   * @throws IllegalArgumentException if it has a fractional second
   */
  public static Duration checkWholeSeconds(final Duration duration) {
    checkArgument(
      duration.getNano() == 0,
      "%s has a fractional second.",
      duration
    );
    return duration;
  }

  /**
   * @param dateTime the date-time to check, with no fractional second
   * @return {@code dateTime}, unchanged
   * @throws IllegalArgumentException if it has a fractional second
   */
  public static LocalDateTime checkWholeSeconds(final LocalDateTime dateTime) {
    checkArgument(
      dateTime.getNano() == 0,
      "%s has a fractional second.",
      dateTime
    );
    return dateTime;
  }

  /**
   * @param time the time of day to check, with no fractional second
   * @return {@code time}, unchanged
   * @throws IllegalArgumentException if it has a fractional second
   */
  public static LocalTime checkWholeSeconds(final LocalTime time) {
    checkArgument(time.getNano() == 0, "%s has a fractional second.", time);
    return time;
  }

  /**
   * Throws an {@link IllegalArgumentException} if {@code value} is {@code null}
   * or {@code NaN} (a {@link Double} or {@link Float}).
   *
   * @param <T>                  the type of {@code value}
   * @param value                the value to check
   * @param errorMessageTemplate template formatted with Guava's
   *                             {@code checkArgument} when {@code value} is
   *                             missing
   * @param messageArgument      value substituted for the template's
   *                             {@code %s}
   * @return {@code value}, unchanged
   * @throws IllegalArgumentException if {@code value} is missing
   */
  public static <T> T checkNotMissing(
    final T value,
    final String errorMessageTemplate,
    final Object messageArgument
  ) {
    checkArgument(!isMissing(value), errorMessageTemplate, messageArgument);
    return value;
  }

  /**
   * Throws an {@link IllegalArgumentException} if {@code value} is {@code null}
   * or {@code NaN} (a {@link Double} or {@link Float}).
   *
   * @param <T>                   the type of {@code value}
   * @param value                 the value to check
   * @param errorMessageTemplate  template formatted with Guava's
   *                              {@code checkArgument} when {@code value} is
   *                              missing
   * @param firstMessageArgument  first value substituted for {@code %s}
   * @param secondMessageArgument second value substituted for {@code %s}
   * @return {@code value}, unchanged
   * @throws IllegalArgumentException if {@code value} is missing
   */
  public static <T> T checkNotMissing(
    final T value,
    final String errorMessageTemplate,
    final Object firstMessageArgument,
    final Object secondMessageArgument
  ) {
    checkArgument(
      !isMissing(value),
      errorMessageTemplate,
      firstMessageArgument,
      secondMessageArgument
    );
    return value;
  }

  /**
   * Throws an {@link IllegalArgumentException} if {@code value} is {@code null}
   * or {@code NaN} (a {@link Double} or {@link Float}).
   *
   * @param <T>                   the type of {@code value}
   * @param value                 the value to check
   * @param errorMessageTemplate  template formatted with Guava's
   *                              {@code checkArgument} when {@code value} is
   *                              missing
   * @param firstMessageArgument  first value substituted for {@code %s}
   * @param secondMessageArgument second value substituted for {@code %s}
   * @param thirdMessageArgument  third value substituted for {@code %s}
   * @return {@code value}, unchanged
   * @throws IllegalArgumentException if {@code value} is missing
   */
  public static <T> T checkNotMissing(
    final T value,
    final String errorMessageTemplate,
    final Object firstMessageArgument,
    final Object secondMessageArgument,
    final Object thirdMessageArgument
  ) {
    checkArgument(
      !isMissing(value),
      errorMessageTemplate,
      firstMessageArgument,
      secondMessageArgument,
      thirdMessageArgument
    );
    return value;
  }

  private static boolean isMissing(final Object value) {
    return (
      value == null ||
      (value instanceof final Double number && Double.isNaN(number)) ||
      (value instanceof final Float number && Float.isNaN(number))
    );
  }
}
