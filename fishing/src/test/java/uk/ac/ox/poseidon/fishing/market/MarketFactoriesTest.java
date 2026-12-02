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

package uk.ac.ox.poseidon.fishing.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

final class MarketFactoriesTest {

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);
  private final EventManager eventManager = mock(EventManager.class);
  private final PortGrid portGrid = mock(PortGrid.class);
  private final Port portA = port("A", new Cell(1, 2));
  private final Port portB = port("B", new Cell(3, 4));

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  private Port port(final String code, final Cell cell) {
    final Port port = mock(Port.class);
    when(port.getCode()).thenReturn(code);
    when(portGrid.getCell(port)).thenReturn(cell);
    return port;
  }

  @Test
  void createsOneBiomassMarketPerPortInTheGivenCurrency() {
    when(portGrid.getPorts()).thenReturn(Stream.of(portA, portB));

    final List<BiomassMarket> markets = resolve(
      new OneBiomassMarketPerPortFactory(
        globally(portGrid),
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(markets)
      .extracting(BiomassMarket::getPort, BiomassMarket::getCode)
      .containsExactly(tuple(portA, "A"), tuple(portB, "B"));
    assertThat(markets)
      .extracting(BiomassMarket::getCurrencyUnit)
      .containsOnly(CurrencyUnit.EUR);
  }

  @Test
  void numbersEachMarketsSalesUnderItsPortsCodeWithItsOwnCounter() {
    when(portGrid.getPorts()).thenReturn(Stream.of(portA, portB));
    final List<BiomassMarket> markets = resolve(
      new OneBiomassMarketPerPortFactory(
        globally(portGrid),
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();
    final BiomassMarket marketA = markets.get(0);
    final BiomassMarket marketB = markets.get(1);

    assertThat(
      List.of(saleId(marketA), saleId(marketB), saleId(marketA))
    ).containsExactly("A0", "B0", "A1");
  }

  private String saleId(final BiomassMarket market) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getHomePort()).thenReturn(Optional.of(market.getPort()));
    return market
      .sell(
        vessel,
        CategorisedCatch.empty(),
        LocalDateTime.of(2000, 1, 1, 0, 0)
      )
      .getId();
  }

  @Test
  void placesEachMarketAtItsPortsCell() {
    final ModelGrid modelGrid = mock(ModelGrid.class);
    when(modelGrid.getGridWidth()).thenReturn(10);
    when(modelGrid.getGridHeight()).thenReturn(10);
    when(portGrid.getModelGrid()).thenReturn(modelGrid);
    final Market marketA = MarketGridTest.market(portA);
    final Market marketB = MarketGridTest.market(portB);

    final MarketGrid grid = resolve(
      new MarketGridFactory<SimulationScope<?>>(
        globally(portGrid),
        globally(List.of(marketA, marketB))
      ),
      scope
    ).get();

    assertThat(grid.getCell(marketA)).isEqualTo(new Cell(1, 2));
    assertThat(grid.getCell(marketB)).isEqualTo(new Cell(3, 4));
    assertThat(grid.getMarket(portB)).isSameAs(marketB);
  }
}
