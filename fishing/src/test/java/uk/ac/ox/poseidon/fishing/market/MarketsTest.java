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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.geography.ports.Port;

class MarketsTest {

  private final Port portA = testPort("A");
  private final Port portB = testPort("B");
  private final Market marketA = market(portA, "A");
  private final Market marketB = market(portB, "B");

  static Market market(final Port port, final String code) {
    final Market market = mock(Market.class);
    when(market.getPort()).thenReturn(port);
    when(market.getCode()).thenReturn(code);
    return market;
  }

  @Test
  void streamsMarketsInTheOrderGiven() {
    final Markets markets = new Markets(List.of(marketB, marketA));

    assertThat(markets.stream()).containsExactly(marketB, marketA);
  }

  @Test
  void findsTheMarketOfAPortWithoutScanningEveryMarket() {
    final Markets markets = new Markets(List.of(marketA, marketB));
    clearInvocations(marketA, marketB);

    assertThat(markets.marketAt(portA)).isSameAs(marketA);
    verify(marketB, never()).getPort();
  }

  @Test
  void throwsWithoutAMarketForThePortAndNamesThePort() {
    final Markets markets = new Markets(List.of(marketB));

    assertThatThrownBy(() -> markets.marketAt(portA))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(portA.toString());
  }

  @Test
  void refusesTwoMarketsAtOnePortAndNamesThePort() {
    final Market duplicateMarket = market(portA, "C");

    assertThatThrownBy(() -> new Markets(List.of(marketA, duplicateMarket)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(portA.toString());
  }

  @Test
  void refusesTwoMarketsWithOneCodeAndNamesTheCode() {
    final Market duplicateMarket = market(portB, "A");

    assertThatThrownBy(() -> new Markets(List.of(marketA, duplicateMarket)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("A");
  }

  @Test
  void looksMarketsUpByCode() {
    final Markets markets = new Markets(List.of(marketA, marketB));

    assertThat(markets.marketWithCode("B")).isEqualTo(Optional.of(marketB));
    assertThat(markets.marketWithCode("C")).isEmpty();
  }
}
