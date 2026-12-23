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

import com.badlogic.gdx.ai.btree.LoopDecorator;
import com.badlogic.gdx.ai.btree.Task;
import lombok.NonNull;
import uk.ac.ox.poseidon.core.Clock;

/**
 * A loop over one child task. Each iteration that continues the loop must
 * report {@code RUNNING} before completing, so the loop yields to the
 * simulation before running the child again. A terminating iteration may
 * complete without reporting {@code RUNNING}.
 *
 * @param <A> the type of agent running the loop
 */
public abstract class AbstractLoopTask<A> extends LoopDecorator<A> {

  private final Clock clock;
  private final String agentLabel;
  private boolean iterationReportedRunning;

  /**
   * @param clock      the simulation clock used in the diagnostic
   * @param agentLabel the label of the agent running the loop
   * @throws NullPointerException if either argument is null
   */
  protected AbstractLoopTask(
    final @NonNull Clock clock,
    final @NonNull String agentLabel
  ) {
    this.clock = clock;
    this.agentLabel = agentLabel;
  }

  /** Clears any record of running before the first iteration. */
  @Override
  public void start() {
    iterationReportedRunning = false;
    super.start();
  }

  /** Records that the iteration reported running and propagates that status. */
  @Override
  public void childRunning(
    final Task<A> runningChild,
    final Task<A> reportingTask
  ) {
    iterationReportedRunning = true;
    super.childRunning(runningChild, reportingTask);
  }

  /** Discards the iteration's running state on termination or cancellation. */
  @Override
  public void end() {
    iterationReportedRunning = false;
    super.end();
  }

  /** Clears the iteration's running state before this task is reused. */
  @Override
  public void reset() {
    iterationReportedRunning = false;
    super.reset();
  }

  /** Clears the iteration's running state when resetting the subtree. */
  @Override
  public void resetTask() {
    iterationReportedRunning = false;
    super.resetTask();
  }

  /**
   * Starts another iteration once the current one has taken time.
   *
   * @throws IllegalStateException if the current iteration never reported
   *                               {@code RUNNING}
   */
  protected final void continueLoop() {
    if (!iterationReportedRunning) {
      throw new IllegalStateException(
        "At %s, %s's loop iteration finished without any task taking time.".formatted(
          clock.now(),
          agentLabel
        )
      );
    }
    iterationReportedRunning = false;
    loop = true;
  }

  /** Stops looping before reporting success to the parent and listeners. */
  protected final void stopLoopAndSucceed() {
    loop = false;
    success();
  }

  /**
   * @throws UnsupportedOperationException always, since POSEIDON builds
   *                                       behaviour trees afresh for each agent
   */
  @Override
  protected Task<A> copyTo(final Task<A> task) {
    throw new UnsupportedOperationException(
      "Behaviour trees are built afresh for each agent."
    );
  }
}
