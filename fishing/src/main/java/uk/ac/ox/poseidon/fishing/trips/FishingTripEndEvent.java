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

package uk.ac.ox.poseidon.fishing.trips;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.events.HasDateTime;
import uk.ac.ox.poseidon.fishing.vessels.FishingTrip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * Broadcast when a {@link FishingTrip} ends. Listen for it, rather than for a
 * {@link TripEndEvent}, to take fishing trips only.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class FishingTripEndEvent
  extends TripEndEvent
  implements FishingTripEvent, HasDateTime
{

  @Override
  public LocalDateTime getDateTime() {
    return getEndDateTime();
  }

  /**
   * @param vessel         the vessel that took the fishing trip
   * @param endDateTime    when the trip ended
   * @param destinations   every destination assigned to the trip, in
   *                       assignment order
   * @param balances       the balances of the trip's account, once its costs
   *                       were charged
   * @param totalTimeAtSea the trip's time at sea, less its port calls
   */
  public FishingTripEndEvent(
    final Vessel vessel,
    final LocalDateTime endDateTime,
    final ImmutableList<Destination> destinations,
    final ImmutableMap<CurrencyUnit, Money> balances,
    final Duration totalTimeAtSea
  ) {
    super(vessel, endDateTime, destinations, balances, totalTimeAtSea);
  }
}
