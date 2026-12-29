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

import static java.math.RoundingMode.HALF_EVEN;
import static tech.units.indriya.quantity.Quantities.getQuantity;
import static tech.units.indriya.unit.Units.KILOGRAM;

import com.google.common.math.DoubleMath;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import javax.measure.Unit;
import javax.measure.quantity.Mass;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.Value;
import org.joda.money.BigMoney;
import org.joda.money.Money;
import uk.ac.ox.poseidon.biology.Content;

/**
 * A price per unit of biomass, e.g. "40000 IDR / kg". The rate keeps every
 * decimal of its {@link BigMoney} {@link #amount}; rounding happens only when
 * turning a content's value into payable minor units or {@link Money}.
 */
@Value
public class Price {

  /** The exact amount paid per {@link #biomassUnit}. */
  @NonNull
  BigMoney amount;

  /** The unit of mass {@link #amount} is quoted per. */
  @NonNull
  Unit<Mass> biomassUnit;

  @Getter(AccessLevel.NONE)
  double minorUnitsPerKg;

  /**
   * @param amount      the exact amount paid per {@code biomassUnit}
   * @param biomassUnit the unit of mass {@code amount} is quoted per
   */
  @SuppressFBWarnings(
    value = "EI2",
    justification = "Price stores BigMoney/Unit references by design; they are treated as value objects."
  )
  public Price(
    final @NonNull BigMoney amount,
    final @NonNull Unit<Mass> biomassUnit
  ) {
    this.amount = amount;
    this.biomassUnit = biomassUnit;
    final double kgPerUnit = getQuantity(1, biomassUnit)
      .to(KILOGRAM)
      .getValue()
      .doubleValue();
    final double minorUnitsPerMajorUnit = Math.pow(
      10,
      amount.getCurrencyUnit().getDecimalPlaces()
    );
    this.minorUnitsPerKg =
      (amount.getAmount().doubleValue() * minorUnitsPerMajorUnit) / kgPerUnit;
  }

  /**
   * @return this price's value for {@code content}'s biomass, rounded half-even
   *         to the currency's minor unit
   */
  public Money valueFor(final Content content) {
    return Money.ofMinor(amount.getCurrencyUnit(), valueInMinorUnits(content));
  }

  /**
   * @return the value of {@code content} in whole minor units of this price's
   *         currency, rounded half-even
   * @throws ArithmeticException if the value is NaN, infinite or outside the
   *                             range of a {@code long}
   */
  long valueInMinorUnits(final Content content) {
    return DoubleMath.roundToLong(minorUnitsPerKg * content.asKg(), HALF_EVEN);
  }

  @Override
  public String toString() {
    return amount + " / " + biomassUnit;
  }
}
