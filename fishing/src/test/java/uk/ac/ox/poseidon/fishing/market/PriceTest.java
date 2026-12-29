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

import static org.assertj.core.api.Assertions.assertThat;
import static tech.units.indriya.unit.Units.GRAM;
import static tech.units.indriya.unit.Units.KILOGRAM;

import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.biomass.Biomass;

final class PriceTest {

  @Test
  void convertsAPricePerGramToAPricePerKilogram() {
    final Price price = new Price(BigMoney.of(CurrencyUnit.EUR, 2.0), GRAM);

    assertThat(price.valueInMinorUnits(Biomass.ofKg(1))).isEqualTo(200_000L);
    assertThat(
      price.valueFor(Biomass.ofKg(0.5)).getAmount()
    ).isEqualByComparingTo("1000.00");
  }

  @Test
  void keepsAPricePerKilogramAsIs() {
    final Price price = new Price(BigMoney.of(CurrencyUnit.EUR, 2.0), KILOGRAM);

    assertThat(price.valueFor(Biomass.ofKg(3))).isEqualTo(
      Money.of(CurrencyUnit.EUR, 6.0)
    );
  }

  @Test
  void keepsSubCentDecimalsWhenSellingLargeQuantities() {
    final Price price = new Price(
      BigMoney.of(CurrencyUnit.EUR, 0.0025),
      KILOGRAM
    );

    assertThat(price.getAmount()).isEqualTo(
      BigMoney.of(CurrencyUnit.EUR, 0.0025)
    );
    assertThat(price.valueFor(Biomass.ofKg(10_000))).isEqualTo(
      Money.of(CurrencyUnit.EUR, 25.0)
    );
  }

  @Test
  void roundsToTheCurrencysMinorUnitsForZeroAndThreeDecimalCurrencies() {
    final CurrencyUnit clp = CurrencyUnit.of("CLP");
    final CurrencyUnit kwd = CurrencyUnit.of("KWD");
    final Price clpPrice = new Price(BigMoney.of(clp, 10.6), KILOGRAM);
    final Price kwdPrice = new Price(BigMoney.of(kwd, 1.2346), KILOGRAM);

    assertThat(clpPrice.valueInMinorUnits(Biomass.ofKg(1))).isEqualTo(11L);
    assertThat(clpPrice.valueFor(Biomass.ofKg(1))).isEqualTo(
      Money.ofMinor(clp, 11L)
    );
    assertThat(kwdPrice.valueInMinorUnits(Biomass.ofKg(1))).isEqualTo(1235L);
    assertThat(kwdPrice.valueFor(Biomass.ofKg(1))).isEqualTo(
      Money.ofMinor(kwd, 1235L)
    );
  }
}
