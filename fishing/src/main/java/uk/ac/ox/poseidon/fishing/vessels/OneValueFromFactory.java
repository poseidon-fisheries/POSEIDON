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

package uk.ac.ox.poseidon.fishing.vessels;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.providers.constant.Constant;

/**
 * An {@link AgentLevelFactory} that asks the given reporter once per vessel
 * and produces a {@link Constant} of that answer. The reporter is asked with
 * no context. A fixed level keeps a random draw at one per vessel for this
 * factory. Built via
 * {@link Factories#oneValueFrom(ReporterFactory)}.
 *
 * @param <R> the type of the result
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class OneValueFromFactory<R>
  extends AgentLevelFactory<Vessel, Reporter<Object, Object, R>>
  implements ReporterFactory<AgentScope<? extends Vessel>, Object, Object, R>
{

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Void,
    ? super Void,
    ? extends R
  > delegate;

  @Override
  protected Reporter<Object, Object, R> newInstance(
    final AgentScope<Vessel> scope
  ) {
    return new Constant<>(resolve(delegate, scope).get().apply(null, null));
  }
}
