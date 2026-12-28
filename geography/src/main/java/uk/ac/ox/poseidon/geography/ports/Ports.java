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

import static com.google.common.collect.ImmutableMap.toImmutableMap;
import static java.util.function.Function.identity;

import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Stream;

/** The fixed set of ports covered by a model, in the order given. */
public final class Ports {

  private final ImmutableMap<String, Port> portsByCode;

  /**
   * @param ports the ports covered by the model, in scenario order
   * @throws IllegalArgumentException if two ports have the same code
   */
  public Ports(final Collection<Port> ports) {
    portsByCode = ports
      .stream()
      .collect(toImmutableMap(Port::getCode, identity()));
  }

  /** @return the port with the given code, if the model has it */
  public Optional<Port> portWithCode(final String code) {
    return Optional.ofNullable(portsByCode.get(code));
  }

  /** @return the model's ports in the order given */
  public Stream<Port> stream() {
    return portsByCode.values().stream();
  }
}
