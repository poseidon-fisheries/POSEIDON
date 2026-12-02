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
 * Converts a thing into worth in its owner's circumstances, with higher values
 * preferred. It values only the thing supplied, independently of the option
 * for which an outcome was remembered. A cost has its own contract. It is a
 * component of the agent whose circumstances it reads, which its build binds.
 *
 * @param <T> the type of thing valued
 */
@FunctionalInterface
public interface Valuation<T> {
  /**
   * Begins one comparison in the owner's current circumstances. The returned
   * function serves that comparison only, must not be retained beyond it, and
   * must not change model state. The model state it reads must stay stable
   * until the comparison finishes; the next comparison reads the then-current
   * state. Its answers do not depend on valuation order.
   *
   * @return the worth of each thing in these circumstances
   */
  ToDoubleFunction<T> forCurrentCircumstances();
}
