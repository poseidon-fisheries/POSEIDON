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
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.ReporterFactory;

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
   * @return a {@link DerivedLevelFactory} for an {@link AllOf} that
   *         short-circuits in the given predicate order
   * @see AllOf
   */
  @SafeVarargs
  public static <C, T> AllOfFactory<C, T> allOf(
    final ReporterFactory<? super C, ? super T, Boolean>... predicates
  ) {
    return new AllOfFactory<C, T>(ImmutableList.copyOf(predicates));
  }

  /**
   * @param predicates factories for the component reporters
   * @return a {@link DerivedLevelFactory} for an {@link AnyOf} that
   *         short-circuits in the given predicate order
   * @see AnyOf
   */
  @SafeVarargs
  public static <C, T> AnyOfFactory<C, T> anyOf(
    final ReporterFactory<? super C, ? super T, Boolean>... predicates
  ) {
    return new AnyOfFactory<C, T>(ImmutableList.copyOf(predicates));
  }

  /**
   * @param predicate factory for the reporter to negate
   * @return a {@link DerivedLevelFactory} for a {@link Not} wrapping the
   *         resolved reporter
   * @see Not
   */
  public static <C, T> NotFactory<C, T> not(
    final ReporterFactory<? super C, ? super T, Boolean> predicate
  ) {
    return new NotFactory<C, T>(predicate);
  }
}
