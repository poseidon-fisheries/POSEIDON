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

package uk.ac.ox.poseidon.core.events;

import uk.ac.ox.poseidon.core.EventPublisherFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for the simulation's event manager, and for scheduling
 * maintenance steppables over the event subsystem.
 */
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for the
   *         simulation's {@link EventManager}, as an {@link EventPublisher}
   * @see EventPublisherFactory
   */
  public static EventPublisherFactory eventPublisher() {
    return new EventPublisherFactory();
  }

  /**
   * @param eventAccumulator factory for the accumulator to periodically clear
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for an
   *         {@link EventClearer} over the resolved accumulator
   * @see EventClearer
   */
  public static EventClearerFactory eventClearer(
    final Factory<
      ? super SimulationScope<Void>,
      ? extends EventAccumulator<?>
    > eventAccumulator
  ) {
    return new EventClearerFactory(eventAccumulator);
  }
}
