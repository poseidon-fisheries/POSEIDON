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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import java.math.RoundingMode;
import java.time.Duration;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * The cost of a finished trip's time at sea: its
 * {@linkplain Trip#getTotalTimeAtSea() total time at sea} times its vessel's
 * hourly rate from {@code hourlyCosts}.
 */
@RequiredArgsConstructor
public class TimeAtSeaCost implements Reporter<Object, Trip, Money> {

  @NonNull
  private final Reporter<
    ? super Vessel,
    ? super Void,
    ? extends Money
  > hourlyCosts;

  /**
   * @return {@code hourlyCosts}'s rate for {@code trip}'s vessel, times the
   *         trip's hours at sea
   * @throws IllegalStateException if the trip has not ended
   */
  @Override
  public Money apply(final Object context, final Trip trip) {
    final Duration timeAtSea = trip.getTotalTimeAtSea();
    return hourlyCosts
      .apply(trip.getVessel(), null)
      .multipliedBy(timeAtSea.toSeconds() / 3600.0, RoundingMode.HALF_EVEN);
  }
}
