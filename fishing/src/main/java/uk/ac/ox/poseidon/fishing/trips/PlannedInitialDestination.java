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

import java.util.function.Function;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Agent;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * Reads an agent's held plan's initial destination whether or not its departure
 * has passed. Throws when no plan is held.
 * <p>
 * The agent must have the trip planner this was built with. Where its behaviour
 * may not have built it, list it among the additional components of the agent's
 * specification.
 *
 * @param <C> the type of the agent asked about
 * @param <D> the destination type
 */
@RequiredArgsConstructor
public class PlannedInitialDestination<
  C extends Agent,
  D extends Destination
> implements Reporter<C, Object, D> {

  private final @NonNull Function<
    ? super C,
    ? extends TripPlanner<? extends TripPlan<? extends D>>
  > tripPlanner;

  /** @throws IllegalStateException if no plan is held */
  @Override
  public D apply(final C context, final Object argument) {
    return tripPlanner.apply(context).requirePlan().getInitialDestination();
  }
}
