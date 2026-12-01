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

package uk.ac.ox.poseidon.fishing.trips;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.Value;
import lombok.experimental.NonFinal;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Destination;

/** Broadcast when a {@link Trip} ends, via {@link Trip#endTrip}. */
@Value
@NonFinal
public class TripEndEvent implements TripEvent {

  /** The vessel that took the trip. */
  Vessel vessel;

  /** When the trip ended. */
  LocalDateTime endDateTime;

  /**
   * Every destination assigned to the trip, in assignment order, as
   * {@link Trip#getDestinations()} gave them at its end.
   */
  ImmutableList<Destination> destinations;

  /**
   * The balances of the trip's account, one per currency, once the trip's
   * costs were charged.
   */
  ImmutableMap<CurrencyUnit, Money> balances;

  /**
   * The trip's time at sea, from its start to its arrival in port less its
   * port calls, as {@link Trip#getTotalTimeAtSea()} gives it.
   */
  Duration totalTimeAtSea;
}
