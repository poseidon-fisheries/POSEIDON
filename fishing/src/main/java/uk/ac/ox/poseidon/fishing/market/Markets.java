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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * The fixed set of markets covered by a run, in the order given. A port has at
 * most one market, and each market has its own code.
 */
public final class Markets {

  private final ImmutableMap<Port, Market> marketsByPort;
  private final ImmutableMap<String, Market> marketsByCode;

  /**
   * @param markets the markets covered by the run, in scenario order
   * @throws IllegalArgumentException if two markets are at one port or have one
   *                                  code
   */
  public Markets(final Collection<? extends Market> markets) {
    checkNotNull(markets, "markets must not be null");
    final Map<Port, Market> orderedMarketsByPort = new LinkedHashMap<>();
    final Map<String, Market> orderedMarketsByCode = new LinkedHashMap<>();
    for (final Market market : markets) {
      checkNotNull(market, "market must not be null");
      final Port port = checkNotNull(
        market.getPort(),
        "market port must not be null"
      );
      final String code = checkNotNull(
        market.getCode(),
        "market code must not be null"
      );
      checkArgument(
        !orderedMarketsByPort.containsKey(port),
        "More than one market at port %s.",
        port
      );
      checkArgument(
        !orderedMarketsByCode.containsKey(code),
        "More than one market with code %s.",
        code
      );
      orderedMarketsByPort.put(port, market);
      orderedMarketsByCode.put(code, market);
    }
    this.marketsByPort = ImmutableMap.copyOf(orderedMarketsByPort);
    this.marketsByCode = ImmutableMap.copyOf(orderedMarketsByCode);
  }

  /**
   * @param port the port whose market to find
   * @return the market at {@code port}
   * @throws IllegalStateException if {@code port} has no market
   */
  public Market marketAt(final Port port) {
    checkNotNull(port, "port must not be null");
    final Market market = marketsByPort.get(port);
    checkState(market != null, "No market at port %s.", port);
    return market;
  }

  /** @return the market with the given code, if the run has it */
  public Optional<Market> marketWithCode(final String code) {
    return Optional.ofNullable(marketsByCode.get(code));
  }

  /** @return the run's markets in the order given */
  public Stream<Market> stream() {
    return marketsByPort.values().stream();
  }
}
