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

package uk.ac.ox.poseidon.fishing.tasks.branches;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.Lists;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/** Factories for behavior-tree branch nodes (sequence, selector, parallel). */
@SuppressWarnings("varargs")
public final class Factories {

  private Factories() {}

  /**
   * @param firstTask  factory for the sequence's first task
   * @param otherTasks factories for any subsequent tasks in order
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link com.badlogic.gdx.ai.btree.branch.Sequence}
   * @see DoSequenceFactory
   */
  @SafeVarargs
  public static DoSequenceFactory doSequence(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> firstTask,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    >... otherTasks
  ) {
    return DoSequenceFactory.builder()
      .children(Lists.asList(firstTask, otherTasks))
      .build();
  }

  /**
   * @param firstTask  factory for the selector's first task
   * @param otherTasks factories for any subsequent tasks in order
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link com.badlogic.gdx.ai.btree.branch.Selector}
   * @see DoFallbackFactory
   */
  @SafeVarargs
  public static DoFallbackFactory doFallback(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> firstTask,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    >... otherTasks
  ) {
    return DoFallbackFactory.builder()
      .children(Lists.asList(firstTask, otherTasks))
      .build();
  }
}
