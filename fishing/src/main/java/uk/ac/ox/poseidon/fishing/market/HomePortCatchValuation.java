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

import static lombok.AccessLevel.PACKAGE;

import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.choices.Valuation;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * Values a catch at the prices of the market at its vessel's home port, as it
 * would sell there now: the catch is sorted by the vessel's own
 * {@link CatchCategoriser} and priced by {@link Market#quote}, in the market's
 * currency. Species without a price count as zero. The home port is read, and
 * so the market selected, when a comparison begins; a change of home port or
 * of prices shows at the next comparison. The categoriser is read when each
 * catch is valued.
 */
@RequiredArgsConstructor(access = PACKAGE)
public class HomePortCatchValuation implements Valuation<Bucket> {

  // The vessel's home port, read when a comparison begins.
  private final Supplier<? extends Port> homePort;
  private final Supplier<? extends CatchCategoriser> catchCategoriser;
  private final MarketGrid marketGrid;

  /**
   * @return what a catch would sell for at the vessel's home port now, for one
   *         comparison only; model state must not change during it
   * @throws IllegalStateException if the vessel has no modelled home port, or
   *                               its home port does not have exactly one
   *                               market
   */
  @Override
  public ToDoubleFunction<Bucket> forCurrentCircumstances() {
    final Market market = marketGrid.getMarket(homePort.get());
    return bucket ->
      market.quote(bucket, catchCategoriser.get()).getAmount().doubleValue();
  }
}
