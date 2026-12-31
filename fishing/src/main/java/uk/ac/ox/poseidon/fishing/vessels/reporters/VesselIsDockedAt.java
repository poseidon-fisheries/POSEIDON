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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static com.google.common.base.Preconditions.checkNotNull;

import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * Holds for a vessel docked at the port returned by {@code port}, asked
 * with the same vessel and input on each call. A vessel at sea or absent
 * fails the test.
 */
@RequiredArgsConstructor
public class VesselIsDockedAt<T> implements Reporter<Vessel, T, Boolean> {

  private final Reporter<? super Vessel, ? super T, Port> port;

  /**
   * @throws NullPointerException if {@code port} returns {@code null}
   */
  @Override
  public Boolean apply(final Vessel vessel, final T argument) {
    final Port port = checkNotNull(
      this.port.apply(vessel, argument),
      "No port to test vessel %s against.",
      vessel.getId()
    );
    return vessel.isDockedAt(port);
  }
}
