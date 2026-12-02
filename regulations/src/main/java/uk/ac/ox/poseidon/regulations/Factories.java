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

package uk.ac.ox.poseidon.regulations;

import com.google.common.collect.ImmutableList;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for {@link Regulations} rules: the two base rules,
 * {@link ForbiddenIf} and {@link PermittedIf}, each built from a predicate over
 * the action, and the conjunction of rules, {@link AllOfRegulations}.
 */
@SuppressWarnings("varargs")
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link ForbiddenIf}
   * @see ForbiddenIfFactory
   */
  public static <A extends Action<?>> ForbiddenIfFactory<A> forbiddenIf(
    final ReporterFactory<
      ? super SimulationScope<Void>,
      ? super Void,
      ? super A,
      Boolean
    > actionPredicate
  ) {
    return new ForbiddenIfFactory<>(actionPredicate);
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link PermittedIf}
   * @see PermittedIfFactory
   */
  public static <A extends Action<?>> PermittedIfFactory<A> permittedIf(
    final ReporterFactory<
      ? super SimulationScope<Void>,
      ? super Void,
      ? super A,
      Boolean
    > actionPredicate
  ) {
    return new PermittedIfFactory<>(actionPredicate);
  }

  /**
   * @param regulations the rules to combine
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link AllOfRegulations} of the given rules, itself a rule
   * @see AllOfRegulations
   */
  @SafeVarargs
  public static <S extends Scope, A extends Action<?>> AllOfRegulationsFactory<
    S,
    A
  > allOf(
    final Factory<? super S, ? extends Regulations<? super A>>... regulations
  ) {
    return new AllOfRegulationsFactory<S, A>(ImmutableList.copyOf(regulations));
  }
}
