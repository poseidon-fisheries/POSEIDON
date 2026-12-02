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

package uk.ac.ox.poseidon.fishing.choices;

import java.util.function.ToDoubleFunction;

/**
 * The cost of taking an option, with higher costs less desirable. Costs and
 * option values must use the same unit before subtraction. It is a component
 * of the agent that would incur it, which its build binds.
 * @param <T> the type of option costed
 */
@FunctionalInterface
public interface Cost<T> {
  /**
   * Begins one comparison in the owner's current circumstances. The returned
   * function serves that comparison only and must not be retained. The model
   * state it reads must stay stable until the comparison finishes, and costing
   * must not change model state; the next comparison reads the then-current
   * state.
   * @return the cost of each option in those circumstances
   */
  ToDoubleFunction<T> forCurrentCircumstances();
}
