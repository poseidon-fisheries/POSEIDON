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

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} counterpart of {@link Other}, built via
 * {@link Factories#other(ReporterFactory)}.
 * <p>
 * It takes only a reporter whose factory can be built in the simulation's
 * scope, so the compiler refuses one that holds or reads an agent's state,
 * even inside a composition: built for one agent, such a reporter would answer
 * with that agent's state when run for another.
 *
 * @param <A> the type of the agents related
 * @param <R> the type of the result
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class OtherFactory<A, R>
  extends SimulationLevelFactory<Reporter<Object, A, R>>
  implements ReporterFactory<SimulationScope<?>, Object, A, R>
{

  private final ReporterFactory<
    ? super SimulationScope<Void>,
    ? super A,
    ? super Void,
    ? extends R
  > reporter;

  @Override
  protected Reporter<Object, A, R> newInstance(
    final SimulationScope<Void> scope
  ) {
    return new Other<>(resolve(reporter, scope).get());
  }
}
