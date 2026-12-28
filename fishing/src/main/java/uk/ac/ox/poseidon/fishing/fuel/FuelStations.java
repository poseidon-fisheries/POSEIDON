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

package uk.ac.ox.poseidon.fishing.fuel;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * The fixed set of fuel stations covered by a run, in the order given. A port
 * has at most one fuel station.
 */
public final class FuelStations {

  private final ImmutableMap<Port, FuelStation> fuelStationsByPort;

  /**
   * @param fuelStations the fuel stations covered by the run, in scenario order
   * @throws IllegalArgumentException if two fuel stations are at one port
   */
  public FuelStations(final Collection<? extends FuelStation> fuelStations) {
    checkNotNull(fuelStations, "fuelStations must not be null");
    final Map<Port, FuelStation> orderedFuelStationsByPort =
      new LinkedHashMap<>();
    for (final FuelStation fuelStation : fuelStations) {
      checkNotNull(fuelStation, "fuelStation must not be null");
      final Port port = checkNotNull(
        fuelStation.getPort(),
        "fuelStation port must not be null"
      );
      checkArgument(
        !orderedFuelStationsByPort.containsKey(port),
        "More than one fuel station at port %s.",
        port
      );
      orderedFuelStationsByPort.put(port, fuelStation);
    }
    this.fuelStationsByPort = ImmutableMap.copyOf(orderedFuelStationsByPort);
  }

  /**
   * @param port the port whose fuel station to find
   * @return the fuel station at {@code port}
   * @throws IllegalStateException if {@code port} has no fuel station
   */
  public FuelStation fuelStationAt(final Port port) {
    checkNotNull(port, "port must not be null");
    final FuelStation fuelStation = fuelStationsByPort.get(port);
    checkState(fuelStation != null, "No fuel station at port %s.", port);
    return fuelStation;
  }

  /** @return the run's fuel stations in the order given */
  public Stream<FuelStation> stream() {
    return fuelStationsByPort.values().stream();
  }
}
