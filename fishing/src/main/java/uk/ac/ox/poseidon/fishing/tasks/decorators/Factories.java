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

package uk.ac.ox.poseidon.fishing.tasks.decorators;

import static uk.ac.ox.poseidon.core.Factories.clock;

import com.badlogic.gdx.ai.btree.Task;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/** Factories for behavior-tree decorator nodes wrapping a single child task. */
public final class Factories {

  private Factories() {}

  /**
   * @param child the child task to decorate
   * @return an {@link AgentLevelFactory} for a
   *         {@link RepeatUntilFailure}
   * @see RepeatUntilFailure
   */
  public static RepeatUntilFailureFactory repeatUntilFailure(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child
  ) {
    return new RepeatUntilFailureFactory(child, clock());
  }

  /**
   * @param child the child task to decorate
   * @return an {@link AgentLevelFactory} for a
   *         {@link RepeatUntilSuccess}
   * @see RepeatUntilSuccess
   */
  public static RepeatUntilSuccessFactory repeatUntilSuccess(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child
  ) {
    return new RepeatUntilSuccessFactory(child, clock());
  }

  /**
   * @param child the child task to decorate
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link com.badlogic.gdx.ai.btree.decorator.Invert}
   * @see InvertFactory
   */
  public static InvertFactory invert(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child
  ) {
    return new InvertFactory(child);
  }

  /**
   * @param child the child task to decorate
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link com.badlogic.gdx.ai.btree.decorator.AlwaysSucceed}
   * @see AlwaysSucceedFactory
   */
  public static AlwaysSucceedFactory alwaysSucceed(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child
  ) {
    return new AlwaysSucceedFactory(child);
  }

  /**
   * @param child the child task to decorate
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link com.badlogic.gdx.ai.btree.decorator.AlwaysFail}
   * @see AlwaysFailFactory
   */
  public static AlwaysFailFactory alwaysFail(
    final Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>> child
  ) {
    return new AlwaysFailFactory(child);
  }
}
