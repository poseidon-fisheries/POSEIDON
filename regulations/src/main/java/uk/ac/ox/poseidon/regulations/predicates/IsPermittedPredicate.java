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

import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.regulations.Action;
import uk.ac.ox.poseidon.regulations.Regulations;

/**
 * Turns a {@link Regulations} rule back into a yes/no reporter of the agent,
 * the context it is asked for, by first building the {@link Action} the rule
 * judges via {@code actionFunction}. This is what lets a rule be composed with
 * ordinary yes/no logic (see {@link uk.ac.ox.poseidon.core.predicates.logical})
 * alongside other reporters of the agent, rather than composing
 * {@code Regulations} instances directly.
 */
@RequiredArgsConstructor
public class IsPermittedPredicate<
  G,
  A extends Action<G>
> implements Reporter<G, Object, Boolean> {

  private final Reporter<? super G, ? super Void, ? extends A> actionFunction;
  private final Regulations<? super A> regulations;

  @Override
  public Boolean apply(final G context, final Object argument) {
    return regulations.isPermitted(actionFunction.apply(context, null));
  }
}
