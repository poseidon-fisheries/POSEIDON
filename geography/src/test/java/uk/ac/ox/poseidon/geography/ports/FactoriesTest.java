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

package uk.ac.ox.poseidon.geography.ports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.ports.Factories.port;
import static uk.ac.ox.poseidon.geography.ports.Factories.ports;
import static uk.ac.ox.poseidon.geography.ports.Factories.portsFromTable;

import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;

final class FactoriesTest {

  private final DefaultBathymetricGrid bathymetricGrid =
    new DefaultBathymetricGrid(new double[][] { { 0, -1 }, { 0, -1 } });

  @Test
  void portsFromTablePlacesPortsInRowOrder() {
    final Table table = Table.create("ports").addColumns(
      StringColumn.create("code", "B", "A"),
      StringColumn.create("name", "Bravo", "Alpha"),
      DoubleColumn.create("lon", 0.25, 1.75),
      DoubleColumn.create("lat", 1.25, 1.5)
    );

    final Ports ports = resolve(
      portsFromTable(
        globally(table),
        "code",
        "name",
        "lon",
        "lat",
        globally(bathymetricGrid)
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(ports.stream().map(Port::getCode)).containsExactly("B", "A");
    final Port port = ports.portWithCode("B").orElseThrow();
    assertThat(port.getName()).isEqualTo("Bravo");
    assertThat(port.getPoint()).isEqualTo(new Double2D(0.25, 1));
  }

  @Test
  void givesThePortsInTheOrderTheyWereGivenAndFindsThemByCode() {
    final var bravo = port(
      "B",
      "Bravo",
      globally(new Coordinate(1.75, 1.5)),
      globally(bathymetricGrid)
    );
    final var alpha = port(
      "A",
      "Alpha",
      globally(new Coordinate(0.25, 1.25)),
      globally(bathymetricGrid)
    );
    final var portsFactory = ports(bravo, alpha);

    final Ports ports = resolve(portsFactory, GLOBAL_SCOPE).get();

    assertThat(ports.stream()).containsExactly(
      resolve(bravo, GLOBAL_SCOPE).get(),
      resolve(alpha, GLOBAL_SCOPE).get()
    );
    assertThat(ports.portWithCode("A")).containsSame(
      resolve(alpha, GLOBAL_SCOPE).get()
    );
    assertThat(ports.portWithCode("C")).isEmpty();
    assertThat(resolve(portsFactory, GLOBAL_SCOPE).get()).isSameAs(ports);
  }

  @Test
  void refusesTwoPortsWithTheSameCode() {
    final var firstPort = port(
      "A",
      "Alpha",
      globally(new Coordinate(0.25, 1.25)),
      globally(bathymetricGrid)
    );
    final var secondPort = port(
      "A",
      "Another harbour",
      globally(new Coordinate(1.75, 1.5)),
      globally(bathymetricGrid)
    );

    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        resolve(ports(firstPort, secondPort), GLOBAL_SCOPE).get()
      )
      .withMessageContaining("A");
  }

  @Test
  void travelCellLookupRefusesAnotherPortWithTheSameCodeAndCell() {
    final var portFactory = port(
      "A",
      "Alpha",
      globally(new Coordinate(0.25, 1.25)),
      globally(bathymetricGrid)
    );
    final var otherPortFactory = port(
      "A",
      "Another harbour",
      globally(new Coordinate(0.75, 1.25)),
      globally(bathymetricGrid)
    );
    final Ports ports = resolve(ports(portFactory), GLOBAL_SCOPE).get();
    final Port port = ports.portWithCode("A").orElseThrow();
    final Port otherPort = resolve(otherPortFactory, GLOBAL_SCOPE).get();

    assertThat(port.getCell(ports)).isEqualTo(otherPort.getCell());
    assertThatIllegalArgumentException()
      .isThrownBy(() -> otherPort.getCell(ports))
      .withMessageContaining("Another harbour");
  }
}
