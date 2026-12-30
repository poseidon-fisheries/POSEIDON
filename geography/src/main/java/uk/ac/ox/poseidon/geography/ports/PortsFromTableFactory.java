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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;

/**
 * A {@link DerivedLevelFactory} for {@link Ports}, built via
 * {@link Factories#portsFromTable}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PortsFromTableFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  Ports
> {

  private final Factory<? super S, Table> table;
  private final String portCodeColumnName;
  private final String portNameColumnName;
  private final String longitudeColumnName;
  private final String latitudeColumnName;
  private final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid;

  @Override
  protected Ports newInstance(final S scope) {
    final BathymetricGrid bathymetricGrid = resolve(
      this.bathymetricGrid,
      scope
    ).get();
    return new Ports(
      resolve(table, scope)
        .get()
        .stream()
        .map(row ->
          PortPlacement.createPort(
            row.getString(portCodeColumnName),
            row.getString(portNameColumnName),
            new Coordinate(
              row.getNumber(longitudeColumnName),
              row.getNumber(latitudeColumnName)
            ),
            bathymetricGrid
          )
        )
        .toList()
    );
  }
}
