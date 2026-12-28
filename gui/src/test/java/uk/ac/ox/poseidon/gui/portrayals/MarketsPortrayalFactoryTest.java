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

package uk.ac.ox.poseidon.gui.portrayals;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.market.Factories.oneBiomassMarketPerPort;
import static uk.ac.ox.poseidon.geography.Factories.coordinate;
import static uk.ac.ox.poseidon.geography.ports.Factories.port;
import static uk.ac.ox.poseidon.geography.ports.Factories.ports;

import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import sim.field.continuous.Continuous2D;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.market.Markets;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;

class MarketsPortrayalFactoryTest {

  @Test
  void drawsEachMarketAtItsPortsCoastalPoint() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { -1, 0, -1 }
    });
    final var northPort = port(
      "N",
      "North harbour",
      coordinate(0.25, 1.8),
      globally(bathymetricGrid)
    );
    final var southPort = port(
      "S",
      "South harbour",
      coordinate(0.75, 1.2),
      globally(bathymetricGrid)
    );
    final var portsFactory = ports(northPort, southPort);
    final var marketsFactory = oneBiomassMarketPerPort(portsFactory, "EUR");
    final var portrayalFactory = new MarketsPortrayalFactory(
      marketsFactory,
      globally(bathymetricGrid.getModelGrid())
    );
    final Simulation simulation = new Scenario(
      LocalDateTime.of(2026, 1, 1, 0, 0),
      Map.of("ports", portsFactory, "markets", marketsFactory)
    ).startNewSimulation(1);
    final var scope = SimulationScope.of(simulation);
    final Markets markets = simulation.getComponent(Markets.class);

    final var portrayal = resolve(portrayalFactory, scope).get();
    final Continuous2D field = (Continuous2D) portrayal.getField();

    assertThat(
      field.getObjectLocation(markets.marketWithCode("N").orElseThrow())
    ).isEqualTo(new Double2D(0.25, 1));
    assertThat(
      field.getObjectLocation(markets.marketWithCode("S").orElseThrow())
    ).isEqualTo(new Double2D(0.75, 2));
    simulation.finish();
  }
}
