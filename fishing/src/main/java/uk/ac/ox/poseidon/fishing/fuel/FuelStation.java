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

package uk.ac.ox.poseidon.fishing.fuel;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static java.math.RoundingMode.CEILING;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkPositive;

import java.time.Duration;
import java.util.function.Function;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.Value;
import org.joda.money.BigMoney;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * A single fuel station at a {@link Port}, selling fuel at a per-litre price
 * and a fixed pump rate; each {@link #refill} broadcasts its resulting
 * {@link Purchase} through the station's {@link EventPublisher}. The price per
 * litre is kept unrounded as a {@link BigMoney} and read for the station on
 * each sale, so it can vary over the run or between stations; only the total
 * charged for a fill is rounded (up, to the currency's minor unit). Everything
 * else about a station is fixed for its lifetime. A station is equal only to
 * itself: it is a thing in the model, not a value.
 */
@Getter
@ToString
public class FuelStation {

  private final @NonNull Port port;
  private final @NonNull String code;
  private final @NonNull EventPublisher eventPublisher;

  // read through getPricePerLitre, which a reporter can make throw
  @ToString.Exclude
  private final Function<? super FuelStation, BigMoney> pricePerLitre;

  private final double pumpRateInLitresPerMinute;

  /**
   * @param port                      the port this station is located at
   * @param code                      this station's unique identifier
   * @param eventPublisher            the event publisher this station reports
   *                                  through
   * @param pricePerLitre             gives the non-negative, unrounded price
   *                                  per litre, read for the station on each
   *                                  sale
   * @param pumpRateInLitresPerMinute the strictly positive pump rate
   */
  public FuelStation(
    final @NonNull Port port,
    final @NonNull String code,
    final @NonNull EventPublisher eventPublisher,
    final @NonNull Function<? super FuelStation, BigMoney> pricePerLitre,
    final double pumpRateInLitresPerMinute
  ) {
    this.port = checkNotNull(port, "port must not be null");
    this.code = checkNotNull(code, "code must not be null");
    this.eventPublisher = checkNotNull(
      eventPublisher,
      "eventPublisher must not be null"
    );
    this.pricePerLitre = checkNotNull(
      pricePerLitre,
      "pricePerLitre must not be null"
    );
    this.pumpRateInLitresPerMinute = checkPositive(
      pumpRateInLitresPerMinute,
      "pumpRateInLitresPerMinute"
    );
  }

  /**
   * @return this station's current unrounded price per litre
   * @throws IllegalArgumentException if the price read is negative
   */
  public BigMoney getPricePerLitre() {
    final BigMoney price = pricePerLitre.apply(this);
    checkArgument(
      !price.isNegative(),
      "pricePerLitre must not be negative but was %s",
      price
    );
    return price;
  }

  /**
   * Tops {@code fuelTank} up to its capacity, charges for and times the fill,
   * and broadcasts the resulting {@link Purchase} through
   * {@link #eventPublisher}. A tank holding more than its capacity gets nothing.
   *
   * @return the completed purchase: litres added, price charged, and time taken
   */
  public Purchase refill(final FuelTank fuelTank) {
    final double litresToAdd = Math.max(
      0,
      fuelTank.getCapacityInLitres() - fuelTank.getCurrentFuelInLitres()
    );
    fuelTank.addFuel(litresToAdd);
    final Purchase purchase = new Purchase(
      litresToAdd,
      priceFor(litresToAdd),
      durationFor(litresToAdd)
    );
    eventPublisher.broadcast(purchase);
    return purchase;
  }

  /** The outcome of a single {@link #refill}. */
  @Value
  public static class Purchase {

    double litres;
    Money price;
    Duration duration;
  }

  /**
   * @return how long pumping {@code litres} takes, at
   *         {@link #pumpRateInLitresPerMinute}
   */
  public Duration durationFor(final double litres) {
    final double seconds = (litres * 60.0) / pumpRateInLitresPerMinute;
    final long durationInSeconds = (long) Math.ceil(seconds);
    return Duration.ofSeconds(durationInSeconds);
  }

  /**
   * @return the price of {@code litres}, at the current exact price per litre,
   *         rounded up to the currency's minor unit
   */
  public Money priceFor(final double litres) {
    return getPricePerLitre().multipliedBy(litres).toMoney(CEILING);
  }
}
