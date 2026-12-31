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

final class BiomassMarketFactoryTest {

  private static final LocalDateTime DATE_TIME = LocalDateTime.of(
    2000,
    1,
    1,
    0,
    0
  );

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope scope = SimulationScope.of(simulation);
  private final Port port = testPort("PORT");
  private final EventManager eventManager = mock(EventManager.class);
  private final Vessel vessel = mock(Vessel.class);

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getHomePort()).thenReturn(Optional.of(port));
  }

  @Test
  void usesTheGivenMarketCode() {
    final BiomassMarket market = resolve(
      new BiomassMarketFactory(
        globally(port),
        "MARKET",
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(market.getCode()).isEqualTo("MARKET");
    assertThat(market.getPort()).isSameAs(port);
    assertThat(market.getCurrencyUnit()).isEqualTo(CurrencyUnit.EUR);
  }

  @Test
  void defaultsTheMarketCodeToThePortsCode() {
    final BiomassMarket market = resolve(
      new BiomassMarketFactory(
        globally(port),
        null,
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(market.getCode()).isEqualTo("PORT");
    assertThat(saleId(market)).isEqualTo("PORT0");
  }

  @Test
  void numbersTheMarketsSalesUnderItsCode() {
    final BiomassMarket market = resolve(
      new BiomassMarketFactory(
        globally(port),
        "MARKET",
        "EUR",
        globally(eventManager)
      ),
      scope
    ).get();

    assertThat(List.of(saleId(market), saleId(market))).containsExactly(
      "MARKET0",
      "MARKET1"
    );
  }

  private String saleId(final BiomassMarket market) {
    return market.sell(vessel, CategorisedCatch.empty(), DATE_TIME).getId();
  }
}
