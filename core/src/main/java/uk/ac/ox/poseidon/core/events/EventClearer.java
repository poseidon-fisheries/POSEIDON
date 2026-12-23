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

package uk.ac.ox.poseidon.core.events;

import static java.lang.System.Logger.Level.DEBUG;
import static uk.ac.ox.poseidon.core.Simulation.log;

import lombok.RequiredArgsConstructor;
import sim.engine.SimState;
import sim.engine.Steppable;

/**
 * A {@link Steppable} that clears a given {@link EventAccumulator} every time
 * it runs, logging how many events were discarded. Scheduled periodically to
 * keep an accumulator from growing unbounded when only recent events matter.
 * It is the run's, like the events it clears. Built via
 * {@link Factories#eventClearer(uk.ac.ox.poseidon.core.Factory)} in this
 * package.
 */
@RequiredArgsConstructor
public class EventClearer implements Steppable {

  private static final System.Logger logger = System.getLogger(
    EventClearer.class.getName()
  );

  private final EventAccumulator<?> accumulator;

  @Override
  public void step(final SimState simState) {
    log(
      logger,
      DEBUG,
      simState,
      "Clearing {0} events from accumulator",
      accumulator.getEvents().count()
    );
    accumulator.clear();
  }
}
