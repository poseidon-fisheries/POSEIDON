/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

package uk.ac.ox.poseidon.geography.ports;

import sim.util.Double2D;

/** Real ports for use in tests. */
public final class PortFixtures {

  private PortFixtures() {}

  /**
   * @return a port named after its code, at a stand-in point (0, 0) for tests
   *         that do not use its location
   */
  public static Port testPort(final String code) {
    return testPort(code, new Double2D(0, 0));
  }

  /** @return a port named after its code, at the given point */
  public static Port testPort(final String code, final Double2D point) {
    return testPort(code, code, point);
  }

  /** @return a port with the given code, name and point */
  public static Port testPort(
    final String code,
    final String name,
    final Double2D point
  ) {
    return new Port(code, name, point);
  }
}
