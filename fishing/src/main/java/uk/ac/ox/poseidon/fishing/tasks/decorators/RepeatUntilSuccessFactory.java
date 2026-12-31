/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.fishing.tasks.decorators;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.badlogic.gdx.ai.btree.Task;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} for {@link RepeatUntilSuccess}, built via
 * {@link Factories#repeatUntilSuccess}.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RepeatUntilSuccessFactory
  extends DecoratorTaskFactory<RepeatUntilSuccess<Vessel>>
{

  private final @NonNull Factory<
    ? super SimulationScope,
    ? extends Clock
  > clock;

  /**
   * @param child factory for the child task to repeat
   * @param clock the simulation clock's factory
   */
  RepeatUntilSuccessFactory(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child,
    @NonNull final Factory<? super SimulationScope, ? extends Clock> clock
  ) {
    super(child);
    this.clock = clock;
  }

  @Override
  protected RepeatUntilSuccess<Vessel> newTask(final AgentScope<Vessel> scope) {
    return new RepeatUntilSuccess<>(
      resolve(clock, scope).get(),
      scope.getAgentLabel()
    );
  }
}
