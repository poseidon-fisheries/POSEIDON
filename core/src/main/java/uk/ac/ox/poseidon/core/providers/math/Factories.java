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

package uk.ac.ox.poseidon.core.providers.math;

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Factories for reporters of numbers computed from the results of two other
 * reporters via a basic math operation (currently max and min). Each keeps
 * {@link Math}'s behaviour, NaN included, so the {@code Double} and
 * {@code Integer} variants stay apart.
 */
@SuppressWarnings("overloads")
public final class Factories {

  private Factories() {}

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return a {@link uk.ac.ox.poseidon.core.ReporterFactory} for a
   *         {@link MaxDouble}
   * @see MaxDouble
   */
  public static <S extends Scope, C> MaxDoubleFactory<S, C> maxDouble(
    final ReporterFactory<? super S, ? super C, ? super Void, Double> a,
    final ReporterFactory<? super S, ? super C, ? super Void, Double> b
  ) {
    return new MaxDoubleFactory<>(a, b);
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return the same as {@link #maxDouble(ReporterFactory, ReporterFactory)}, with a
   *         constant {@code b}
   */
  public static <S extends Scope, C> MaxDoubleFactory<S, C> maxDouble(
    final ReporterFactory<? super S, ? super C, ? super Void, Double> a,
    final double b
  ) {
    return maxDouble(a, constant(b));
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return a {@link uk.ac.ox.poseidon.core.ReporterFactory} for a
   *         {@link MaxInt}
   * @see MaxInt
   */
  public static <S extends Scope, C> MaxIntFactory<S, C> maxInt(
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> a,
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> b
  ) {
    return new MaxIntFactory<>(a, b);
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return a {@link uk.ac.ox.poseidon.core.ReporterFactory} for a
   *         {@link MinDouble}
   * @see MinDouble
   */
  public static <S extends Scope, C> MinDoubleFactory<S, C> minDouble(
    final ReporterFactory<? super S, ? super C, ? super Void, Double> a,
    final ReporterFactory<? super S, ? super C, ? super Void, Double> b
  ) {
    return new MinDoubleFactory<>(a, b);
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return the same as {@link #minDouble(ReporterFactory, ReporterFactory)}, with a
   *         constant {@code b}
   */
  public static <S extends Scope, C> MinDoubleFactory<S, C> minDouble(
    final ReporterFactory<? super S, ? super C, ? super Void, Double> a,
    final double b
  ) {
    return minDouble(a, constant(b));
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return a {@link uk.ac.ox.poseidon.core.ReporterFactory} for a
   *         {@link MinInt}
   * @see MinInt
   */
  public static <S extends Scope, C> MinIntFactory<S, C> minInt(
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> a,
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> b
  ) {
    return new MinIntFactory<>(a, b);
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return the same as {@link #maxInt(ReporterFactory, ReporterFactory)}, with a
   *         constant {@code b}
   */
  public static <S extends Scope, C> MaxIntFactory<S, C> maxInt(
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> a,
    final int b
  ) {
    return maxInt(a, constant(b));
  }

  /**
   * @param a the reporter of one of the two numbers to compare
   * @param b the reporter of the other number to compare
   * @return the same as {@link #minInt(ReporterFactory, ReporterFactory)}, with a
   *         constant {@code b}
   */
  public static <S extends Scope, C> MinIntFactory<S, C> minInt(
    final ReporterFactory<? super S, ? super C, ? super Void, Integer> a,
    final int b
  ) {
    return minInt(a, constant(b));
  }
}
