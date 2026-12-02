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

import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.badlogic.gdx.ai.btree.BranchTask;
import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import lombok.*;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponentScope;

/**
 * A {@link TaskFactory} for a gdx-ai {@link BranchTask}: builds the
 * branch node via {@link #newTask()} and attaches one child, resolved against
 * the current {@link VesselComponentScope}, per entry in {@code children}. See
 * {@link SequenceTaskFactory} and {@link FallbackTaskFactory} for the concrete
 * branch types.
 *
 * @param <T> the concrete {@link BranchTask} type built
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public abstract class BranchTaskFactory<T extends BranchTask<Vessel>> extends TaskFactory<T> {

  @Singular
  private final ImmutableList<
    ? extends Factory<? super VesselComponentScope, ? extends Task<Vessel>>
  > children;

  /**
   * @return a branch node built by {@link #newTask()} with every child in
   *         {@code children} attached
   */
  @Override
  protected T newInstance(final VesselComponentScope scope) {
    final T task = newTask();
    if (children != null) {
      this.children
        .stream()
        .map(t -> resolve(t, scope).get())
        .forEach(task::addChild);
    }
    return task;
  }

  /** @return a freshly built, still childless branch node */
  protected abstract T newTask();
}
