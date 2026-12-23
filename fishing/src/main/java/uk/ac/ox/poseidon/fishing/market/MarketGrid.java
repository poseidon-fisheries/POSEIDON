/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

import static com.google.common.base.Preconditions.checkState;

import java.util.List;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.grids.ObjectGrid;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * The run's {@link Market}s, placed on an {@link ObjectGrid} and keyed by their
 * code. The markets' prices move during the run.
 */
public class MarketGrid extends ObjectGrid<Market> {

  MarketGrid(final ModelGrid modelGrid) {
    super(modelGrid);
  }

  /** @return {@code market}'s code */
  @Override
  protected String getObjectId(final Market market) {
    return market.getCode();
  }

  /**
   * Finds a market by the port it belongs to, not by its cell: ports can share
   * a cell.
   *
   * @param port the port whose market to find
   * @return the one market of {@code port}
   * @throws IllegalStateException if {@code port} does not have exactly one
   *                               market
   */
  public Market getMarket(final Port port) {
    final List<Market> markets = marketsOf(port);
    checkState(
      markets.size() == 1,
      "Expected one market at port %s, found %s.",
      port,
      markets.size()
    );
    return markets.getFirst();
  }

  /**
   * @param port the port whose markets to find
   * @return the markets of {@code port}, by scanning every market; a grid whose
   *         markets never change can index them instead
   */
  protected List<Market> marketsOf(final Port port) {
    return stream()
      .filter(market -> market.getPort().equals(port))
      .toList();
  }
}
