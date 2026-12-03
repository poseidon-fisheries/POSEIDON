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

/**
 * A structure that holds something for each agent registered in it, such as
 * a listener. A build registers in it through {@link AgentScope#register},
 * never directly, so that what it registers is taken back when the agent's
 * {@link Components} end.
 *
 * @param <A> the type of agent registered for
 * @param <T> the type of what is registered
 */
@FunctionalInterface
public interface AgentRegistry<A, T> {
  /**
   * @param agent the agent to register {@code item} for
   * @param item  what to register for {@code agent}
   * @return the teardown that takes {@code item} back out
   */
  Runnable register(A agent, T item);
}
