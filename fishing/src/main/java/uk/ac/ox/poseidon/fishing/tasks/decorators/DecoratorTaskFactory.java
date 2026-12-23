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

import com.badlogic.gdx.ai.btree.Decorator;
import com.badlogic.gdx.ai.btree.Task;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * A {@link TaskFactory} for a gdx-ai {@link Decorator}. Builds the node via
 * {@link #newTask(AgentScope)} and attaches a single child resolved against
 * the vessel's {@link AgentScope}. See {@link AlwaysFailTaskFactory},
 * {@link AlwaysSucceedTaskFactory}, {@link InvertTaskFactory},
 * {@link UntilFailureFactory} and {@link UntilSuccessFactory}.
 *
 * @param <T> the concrete {@link Decorator} type built
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public abstract class DecoratorTaskFactory<T extends Decorator<Vessel>> extends TaskFactory<T> {

  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Task<Vessel>
  > child;

  /**
   * @return a decorator node built by {@link #newTask(AgentScope)} with
   *         {@link #child} attached
   */
  @Override
  protected T newInstance(final AgentScope<Vessel> scope) {
    final T task = newTask(scope);
    task.addChild(resolve(child, scope).get());
    return task;
  }

  /**
   * @param scope the scope of the vessel that will run the task
   * @return a freshly built, still childless decorator node
   */
  protected abstract T newTask(AgentScope<Vessel> scope);
}
