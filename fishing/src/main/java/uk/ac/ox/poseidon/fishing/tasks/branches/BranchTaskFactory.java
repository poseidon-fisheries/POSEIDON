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

package uk.ac.ox.poseidon.fishing.tasks.branches;

import static com.google.common.base.Preconditions.checkArgument;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.badlogic.gdx.ai.btree.BranchTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.utils.Array;
import com.google.common.collect.ImmutableList;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/** A {@link TaskFactory} for a {@link BranchTask} with at least one child. */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public abstract class BranchTaskFactory
  extends TaskFactory<BranchTask<Vessel>>
{

  // A bare YAML key contributes no children and is checked during construction.
  @Singular(ignoreNullCollections = true)
  private final ImmutableList<
    ? extends Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>>
  > children;

  /**
   * @param builder the factory's configuration
   * @throws IllegalArgumentException if the factory has no child tasks
   */
  protected BranchTaskFactory(final BranchTaskFactoryBuilder<?, ?> builder) {
    super(builder);
    children =
      builder.children == null ? ImmutableList.of() : builder.children.build();
    checkArgument(
      !children.isEmpty(),
      "%s needs at least one task.",
      getClass().getSimpleName()
    );
  }

  @Override
  protected BranchTask<Vessel> newInstance(final AgentScope<Vessel> scope) {
    final Array<Task<Vessel>> childTasks = new Array<>(children.size());
    children.forEach(childTaskFactory ->
      childTasks.add(resolve(childTaskFactory, scope).get())
    );
    return newTask(scope, childTasks);
  }

  /**
   * @param scope      the scope of the vessel that runs the branch
   * @param childTasks the resolved child tasks in order
   * @return a branch node with those children
   */
  protected abstract BranchTask<Vessel> newTask(
    final AgentScope<Vessel> scope,
    final Array<Task<Vessel>> childTasks
  );
}
