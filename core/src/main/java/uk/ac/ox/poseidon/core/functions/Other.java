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

package uk.ac.ox.poseidon.core.functions;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A reporter run for another agent: in a test that relates the agent a call is
 * for (the context) to another agent (the input), it runs the given reporter
 * with that other agent as its context, and ignores its own context. A
 * reporter used there without it runs for the agent the call is for, so the
 * other agent is always named:
 * {@code condition(other(homePort()), equal(homePort()))} holds when the other
 * agent's home port is the context's. Built via {@link Factories#other}.
 * <p>
 * The reporter is built for the simulation, not for an agent. One that is an
 * agent's would answer with that agent's state when run for another: it does
 * not compile if its factory is typed on an agent's scope, and is refused when
 * resolved otherwise. One that looks up a component on the agent it is asked
 * about reads the other agent's.
 *
 * @param <A> the type of the agents related
 * @param <R> the type of the result
 */
@RequiredArgsConstructor
public class Other<A, R> implements Reporter<Object, A, R> {

  private final @NonNull Reporter<
    ? super A,
    ? super Void,
    ? extends R
  > reporter;

  @Override
  public R apply(final Object context, final A argument) {
    return reporter.apply(argument, null);
  }
}
