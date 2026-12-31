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
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;

final class MarketFactoriesTest {

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope scope = SimulationScope.of(simulation);
  private final EventManager eventManager = mock(EventManager.class);
  private final Port portA = testPort("A");
  private final Port portB = testPort("B");
  private final Ports ports = new Ports(List.of(portA, portB));

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void createsOneBiomassMarketPerPortInTheGivenCurrency() {
    final Markets markets = resolve(
      new OneBiomassMarketPerPortFactory(
        globally(ports),
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(markets.stream())
      .extracting(Market::getPort, Market::getCode)
      .containsExactly(tuple(portA, "A"), tuple(portB, "B"));
    assertThat(markets.stream())
      .map(BiomassMarket.class::cast)
      .extracting(BiomassMarket::getCurrencyUnit)
      .containsOnly(CurrencyUnit.EUR);
  }

  @Test
  void numbersEachMarketsSalesUnderItsPortsCodeWithItsOwnCounter() {
    final Markets markets = resolve(
      new OneBiomassMarketPerPortFactory(
        globally(ports),
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();
    final BiomassMarket marketA = (BiomassMarket) markets.marketAt(portA);
    final BiomassMarket marketB = (BiomassMarket) markets.marketAt(portB);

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
  void buildsMarketsInOrder() {
    final Market marketA = MarketsTest.market(portA, "A");
    final Market marketB = MarketsTest.market(portB, "B");

    final Markets markets = resolve(
      new MarketsFactory(globally(List.of(marketA, marketB))),
      scope
    ).get();

    assertThat(markets.stream()).containsExactly(marketA, marketB);
    assertThat(markets.marketAt(portB)).isSameAs(marketB);
  }
}
