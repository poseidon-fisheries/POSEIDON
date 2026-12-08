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

package uk.ac.ox.poseidon.fishing.tasks.landings;

import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static com.google.common.base.Preconditions.checkState;

import java.time.Duration;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.market.Market;
import uk.ac.ox.poseidon.fishing.market.MarketGrid;
import uk.ac.ox.poseidon.fishing.market.Sale;
import uk.ac.ox.poseidon.fishing.tasks.ExtendedTripTask;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;

/**
 * Sells the vessel's hold contents to the market of the port it is docked at,
 * which need not be its home port, and credits the trip's account with the
 * proceeds. The market is found by port, not by cell, because ports can share
 * a cell.
 */
@RequiredArgsConstructor
public class LandCatches extends ExtendedTripTask {

  private final Supplier<? extends Hold> hold;
  private final Reporter<? super Vessel, ? super Void, Duration> duration;
  private final Clock clock;
  private final MarketGrid marketGrid;

  /** @return how long landing takes */
  @Override
  protected Duration getDuration() {
    return duration.apply(getVessel(), null);
  }

  /**
   * Sells the vessel's entire hold to the market of the port it is docked at,
   * adding the sale's proceeds (by currency) to the trip's account.
   *
   * @return {@link Status#SUCCEEDED}
   * @throws IllegalStateException if the vessel is not docked, or its port
   *                               does not have exactly one market, or any of
   *                               the catch has no price
   */
  @Override
  protected Status complete() {
    final Vessel vessel = getVessel();
    checkState(
      vessel.isDocked(),
      "Vessel %s is landing while not docked.",
      vessel.getId()
    );
    final Market market = marketGrid.getMarket(vessel.getPortDockedAt());
    final Hold vesselHold = hold.get();
    final Sale sale = market.sellAll(
      vessel,
      vesselHold.getContent(),
      clock.now()
    );
    vesselHold.extractContent();
    sale.summary().values().forEach(getTrip().getAccount()::add);
    return SUCCEEDED;
  }
}
