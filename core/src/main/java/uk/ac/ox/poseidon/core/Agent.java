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

package uk.ac.ox.poseidon.core;

import uk.ac.ox.poseidon.core.events.EventManager;

/**
 * An owner of components below the simulation, one per agent: each agent has
 * its own {@link Components} of what the factories building one component per agent
 * ({@link AgentLevelFactory}) built for it, its own events and its current
 * attributes. Builds reach it only through its {@link AgentScope}.
 */
public interface Agent extends HasAttributes {
  /**
   * A short label telling this agent apart from every other agent in its
   * simulation, over the whole run, unchanged for the agent's life. Messages
   * name the agent by it. Distinctness is a contract on implementations;
   * nothing checks it.
   *
   * @return this agent's label, one line, to sit inside a sentence
   */
  String getLabel();

  /**
   * @return the event manager this agent broadcasts its events on, on which
   *         its components' listeners register
   */
  EventManager getEventManager();

  /**
   * @return the {@link Components} of what the factories building one component per agent
   *         built for this agent
   */
  Components getFactoryComponents();
}
