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

import static uk.ac.ox.poseidon.core.utils.Factories.listOf;

import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;

/** Factories for a port and for the ports of a model. */
public final class Factories {

  private Factories() {}

  /**
   * @param code              the port's unique code
   * @param name              the port's display name
   * @param harbourCoordinate the harbour's longitude and latitude
   * @param bathymetricGrid   the map the port is placed on
   * @return a {@link DerivedLevelFactory} for a {@link Port}
   * @see Port
   */
  public static <S extends Scope> PortFactory<S> port(
    final String code,
    final String name,
    final Factory<? super S, ? extends Coordinate> harbourCoordinate,
    final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid
  ) {
    return new PortFactory<>(code, name, harbourCoordinate, bathymetricGrid);
  }

  /**
   * @param ports the ports the scenario specifies, in their given order
   * @return a {@link DerivedLevelFactory} for the model's {@link Ports}
   * @see Ports
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static <S extends Scope> PortsFactory<S> ports(
    final Factory<? super S, ? extends Port>... ports
  ) {
    return new PortsFactory<>(listOf(ports));
  }

  /**
   * @param table               factory for the table to read
   * @param portCodeColumnName  the name of the column holding port codes
   * @param portNameColumnName  the name of the column holding port names
   * @param longitudeColumnName the name of the column holding port longitudes
   * @param latitudeColumnName  the name of the column holding port latitudes
   * @param bathymetricGrid     the map the ports are placed on
   * @return a {@link DerivedLevelFactory} for the model's {@link Ports} in
   *         table order
   * @see Ports
   */
  public static <S extends Scope> PortsFromTableFactory<S> portsFromTable(
    final Factory<? super S, Table> table,
    final String portCodeColumnName,
    final String portNameColumnName,
    final String longitudeColumnName,
    final String latitudeColumnName,
    final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid
  ) {
    return new PortsFromTableFactory<>(
      table,
      portCodeColumnName,
      portNameColumnName,
      longitudeColumnName,
      latitudeColumnName,
      bathymetricGrid
    );
  }
}
