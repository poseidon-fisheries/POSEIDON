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

import static java.math.RoundingMode.HALF_EVEN;

import java.time.Duration;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.joda.money.BigMoney;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * The cost of a time of a finished trip, such as its time at sea or its time
 * fished: the exact hourly rate for the vessel whose behaviour is charging it
 * times that time in hours, rounded half-even to the currency's minor unit.
 * Both the time and the hourly rate are asked for the same vessel and trip.
 *
 * @param <T> the kind of trip whose time is priced
 */
@RequiredArgsConstructor
public class TimeCost<T extends Trip> implements Reporter<Vessel, T, Money> {

  @NonNull
  private final Reporter<
    ? super Vessel,
    ? super T,
    ? extends BigMoney
  > hourlyRate;

  /** Gives the time to price, for a finished trip. */
  @NonNull
  private final Reporter<? super Vessel, ? super T, ? extends Duration> time;

  /**
   * @return the exact rate for {@code vessel} and {@code trip}, read once,
   *         times the hours of the trip's time, rounded half-even to the
   *         currency's minor unit
   * @throws IllegalStateException if the trip has not ended
   */
  @Override
  public Money apply(final Vessel vessel, final T trip) {
    final Duration duration = time.apply(vessel, trip);
    return hourlyRate
      .apply(vessel, trip)
      .multipliedBy(duration.toSeconds() / 3600.0)
      .toMoney(HALF_EVEN);
  }
}
