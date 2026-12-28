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

package uk.ac.ox.poseidon.fishing.vessels;

import java.time.LocalDateTime;
import lombok.NonNull;
import lombok.Value;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * Where a vessel is: exactly one of absent from the simulated area, docked at
 * a port, or at sea. An absent vessel is neither docked nor at sea: it is not
 * in {@link uk.ac.ox.poseidon.geography.positions.Positions}, and has no
 * position.
 */
public sealed interface Whereabouts {
  /** The vessel is not in the simulated area, so it has no position. */
  @Value
  class Absent implements Whereabouts {}

  /**
   * The vessel is docked at {@code port}, which it holds, in a stay at port
   * that began at {@code portStayStartDateTime}.
   */
  @Value
  class Docked implements Whereabouts {

    /** The port the vessel is docked at. */
    @NonNull
    Port port;

    /**
     * When the vessel's stay at {@link #port} began: when it docked, when it
     * became present, or, for a vessel docked since it was created, when it
     * was created, since creation gives no earlier arrival.
     */
    @NonNull
    LocalDateTime portStayStartDateTime;
  }

  /** The vessel is in the simulated area, away from any port. */
  @Value
  class AtSea implements Whereabouts {}
}
