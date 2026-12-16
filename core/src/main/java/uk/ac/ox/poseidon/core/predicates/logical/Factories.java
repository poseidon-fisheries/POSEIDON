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

package uk.ac.ox.poseidon.core.predicates.logical;

import com.google.common.collect.ImmutableList;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Factories for yes/no reporters combining other yes/no reporters. Each
 * combinator supplies the same context and input to its components. For a
 * fixed result, use
 * {@link uk.ac.ox.poseidon.core.providers.constant.Factories#constant(Object)
 * constant(true)} or {@code constant(false)}.
 */
@SuppressWarnings({ "Convert2Diamond", "varargs" })
public final class Factories {

  private Factories() {}

  /**
   * @param predicates factories for the component reporters
   * @return a {@link ReporterFactory} for an {@link AllOf} that tests the resolved
   *         predicates in order, stopping at the first false result
   * @see AllOf
   */
  @SafeVarargs
  public static <S extends Scope, C, T> AllOfFactory<S, C, T> allOf(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super T,
      Boolean
    >... predicates
  ) {
    return new AllOfFactory<S, C, T>(ImmutableList.copyOf(predicates));
  }

  /**
   * @param predicates factories for the component reporters
   * @return a {@link ReporterFactory} for an {@link AnyOf} that tests the resolved
   *         predicates in order, stopping at the first true result
   * @see AnyOf
   */
  @SafeVarargs
  public static <S extends Scope, C, T> AnyOfFactory<S, C, T> anyOf(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super T,
      Boolean
    >... predicates
  ) {
    return new AnyOfFactory<S, C, T>(ImmutableList.copyOf(predicates));
  }

  /**
   * @param predicate factory for the reporter to negate
   * @return a {@link ReporterFactory} for a {@link Not} wrapping the resolved
   *         reporter
   * @see Not
   */
  public static <S extends Scope, C, T> NotFactory<S, C, T> not(
    final ReporterFactory<? super S, ? super C, ? super T, Boolean> predicate
  ) {
    return new NotFactory<S, C, T>(predicate);
  }
}
