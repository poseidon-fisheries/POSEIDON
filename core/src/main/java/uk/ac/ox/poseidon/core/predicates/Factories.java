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

package uk.ac.ox.poseidon.core.predicates;

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import java.util.Collection;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Factories for yes/no reporters testing a subject against a reference.
 */
@SuppressWarnings({ "Convert2Diamond", "overloads", "varargs" })
public final class Factories {

  private Factories() {}

  /**
   * @param subject   the reporter that reads the subject from the thing tested
   * @param predicate the yes/no reporter the subject is tested against
   * @return a {@link ReporterFactory} for a {@link Condition} stating the
   *         predicate of the subject
   * @see Condition
   */
  public static <S extends Scope, C, T, U> ConditionFactory<
    S,
    C,
    T,
    U
  > condition(
    final ReporterFactory<? super S, ? super C, ? super T, ? extends U> subject,
    final ReporterFactory<? super S, ? super C, ? super U, Boolean> predicate
  ) {
    return new ConditionFactory<S, C, T, U>(subject, predicate);
  }

  /**
   * @param value the constant value to look for in the input collection
   * @return a {@link DerivedLevelFactory} for a {@link Contains} predicate
   * @see Contains
   */
  public static <S extends Scope> ContainsFactory<S, Object, String> contains(
    final String value
  ) {
    return contains(constant(value));
  }

  /**
   * @param value factory for the value to look for in the input collection
   * @return a {@link DerivedLevelFactory} for a {@link Contains} predicate
   * @see Contains
   */
  public static <S extends Scope, C, E> ContainsFactory<S, C, E> contains(
    final ReporterFactory<? super S, ? super C, ? super Void, ? extends E> value
  ) {
    return new ContainsFactory<>(value);
  }

  /**
   * @param reference the reference the resulting predicate tests against
   * @return a {@link ReporterFactory} for an {@link Equal} predicate over the
   *         given literal reference
   * @see Equal
   */
  public static <S extends Scope> EqualFactory<S, Object, String> equal(
    final String reference
  ) {
    return equal(constant(reference));
  }

  /**
   * @param reference factory for the reference to test against
   * @return a {@link ReporterFactory} for an {@link Equal} predicate over the
   *         resolved reference
   * @see Equal
   */
  public static <S extends Scope, C, T> EqualFactory<S, C, T> equal(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super Void,
      ? extends T
    > reference
  ) {
    return new EqualFactory<>(reference);
  }

  /**
   * @param members factory for the collection the resulting predicate tests
   *               membership against
   * @return a {@link ReporterFactory} for an {@link In} predicate over the
   *         resolved collection
   * @see In
   */
  public static <S extends Scope, C, T> InFactory<S, C, T> in(
    final ReporterFactory<
      ? super S,
      ? super C,
      ? super Void,
      ? extends Collection<? extends T>
    > members
  ) {
    return new InFactory<>(members);
  }

  /**
   * @param members factory for the members the tested value must be among
   * @return the same as {@link #in(ReporterFactory)}, over a constant
   *         {@code members}
   */
  public static <S extends Scope, T> InFactory<S, Object, T> in(
    final Factory<? super S, ? extends Collection<? extends T>> members
  ) {
    return in(constant(members));
  }

  /**
   * @param firstMember  a value the tested value may equal
   * @param otherMembers further values the tested value may equal
   * @return the same as {@link #in(Factory)}, over the given members
   */
  @SafeVarargs
  public static <S extends Scope, E extends Enum<E>> InFactory<S, Object, E> in(
    final E firstMember,
    final E... otherMembers
  ) {
    return in(
      object(ImmutableList.copyOf(Lists.asList(firstMember, otherMembers)))
    );
  }

  /**
   * @param firstMember  a value the tested value may equal
   * @param otherMembers further values the tested value may equal
   * @return the same as {@link #in(Factory)}, over the given members
   */
  public static <S extends Scope> InFactory<S, Object, String> in(
    final String firstMember,
    final String... otherMembers
  ) {
    return in(
      object(ImmutableList.copyOf(Lists.asList(firstMember, otherMembers)))
    );
  }

  /**
   * @param firstMember  a value the tested value may equal
   * @param otherMembers further values the tested value may equal
   * @return the same as {@link #in(Factory)}, over the given members
   */
  public static <S extends Scope> InFactory<S, Object, Integer> in(
    final Integer firstMember,
    final Integer... otherMembers
  ) {
    return in(
      object(ImmutableList.copyOf(Lists.asList(firstMember, otherMembers)))
    );
  }

  /**
   * @param firstMember  a value the tested value may equal
   * @param otherMembers further values the tested value may equal
   * @return the same as {@link #in(Factory)}, over the given members
   */
  public static <S extends Scope> InFactory<S, Object, Double> in(
    final Double firstMember,
    final Double... otherMembers
  ) {
    return in(
      object(ImmutableList.copyOf(Lists.asList(firstMember, otherMembers)))
    );
  }
}
