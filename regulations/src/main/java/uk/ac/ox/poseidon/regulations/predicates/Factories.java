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

package uk.ac.ox.poseidon.regulations.predicates;

import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.regulations.Action;
import uk.ac.ox.poseidon.regulations.Regulations;

/**
 * Factories for predicates over agents built on top of the {@link Regulations}
 * model: converting a rule back into an ordinary predicate.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param actionFunction the reporter building, from the agent, the action to
   *                       judge
   * @param regulations    the rule judging it
   * @return a {@link uk.ac.ox.poseidon.core.ReporterFactory} for an
   *         {@link IsPermittedPredicate}
   * @see IsPermittedPredicateFactory
   */
  public static <
    S extends Scope,
    G,
    A extends Action<G>
  > IsPermittedPredicateFactory<S, G, A> isPermitted(
    final ReporterFactory<
      ? super S,
      ? super G,
      ? super Void,
      ? extends A
    > actionFunction,
    final Factory<? super S, ? extends Regulations<? super A>> regulations
  ) {
    return new IsPermittedPredicateFactory<>(actionFunction, regulations);
  }
}
