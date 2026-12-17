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

package uk.ac.ox.poseidon.fishing.trips;

import java.util.Optional;

/**
 * Plans trips and holds the result of the latest planning attempt.
 *
 * @param <P> the plan type
 */
public interface TripPlanner<P extends TripPlan<?>> {
  /** Replaces the held plan or clears it if no trip can be planned. */
  void planTrip();

  /**
   * @return the plan from the latest call to {@link #planTrip()}, or empty
   *         before the first call or when the latest call found no plan
   */
  Optional<P> getPlan();

  /**
   * @return the plan from the latest call to {@link #planTrip()}
   * @throws IllegalStateException before the first call or when the latest
   *                               call found no plan
   */
  default P requirePlan() {
    return getPlan().orElseThrow(() ->
      new IllegalStateException("No trip plan is held.")
    );
  }
}
