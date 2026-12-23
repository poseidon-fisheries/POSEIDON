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

import com.badlogic.gdx.ai.btree.Task;
import uk.ac.ox.poseidon.core.Clock;

/**
 * Runs its child until it reports success, then succeeds.
 *
 * @param <A> the type of agent running the loop
 * @see AbstractLoopTask
 */
public final class RepeatUntilSuccess<A> extends AbstractLoopTask<A> {

  /**
   * @param clock      the simulation clock
   * @param agentLabel the label of the agent running the loop
   */
  public RepeatUntilSuccess(final Clock clock, final String agentLabel) {
    super(clock, agentLabel);
  }

  /** Stops the loop and reports its success. */
  @Override
  public void childSuccess(final Task<A> task) {
    stopLoopAndSucceed();
  }

  /**
   * Continues with another iteration.
   *
   * @throws IllegalStateException if the completed iteration took no time
   */
  @Override
  public void childFail(final Task<A> task) {
    continueLoop();
  }
}
