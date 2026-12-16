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

package uk.ac.ox.poseidon.fishing.tasks;

import static com.badlogic.gdx.ai.btree.Task.Status.RUNNING;

import java.time.Duration;
import lombok.RequiredArgsConstructor;

/**
 * A {@link VesselTask} that runs over the steps its duration spans. For a
 * positive duration it reports {@code RUNNING} until the duration has
 * elapsed. A zero duration spans no steps, so the task completes in the
 * step it starts.
 */
@RequiredArgsConstructor
public abstract class ExtendedTask extends VesselTask {

  /**
   * @return {@link #complete()}'s outcome if the duration is zero or has
   *         elapsed, or {@code RUNNING} after setting the vessel's task
   *         duration on first execution
   * @throws IllegalArgumentException if the duration is negative
   */
  @Override
  public Status execute() {
    final Status outcome;
    if (getStatus() == RUNNING) {
      outcome = complete();
    } else {
      final Duration duration = getDuration();
      outcome = duration.isZero() ? complete() : runFor(duration);
    }
    return outcome;
  }

  /**
   * @return how long this task should run for, computed once, when it starts
   */
  protected abstract Duration getDuration();

  /** @return this task's outcome once {@link #getDuration()} has elapsed */
  protected abstract Status complete();
}
