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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.biomass.Biomass;

final class PriceFactoryTest {

  @Test
  void buildsAPriceInTheCurrencyPerMassUnit() {
    final Price price = resolve(
      PriceFactory.builder()
        .amount(2.5)
        .currencyCode("EUR")
        .massUnit("t")
        .build(),
      GLOBAL_SCOPE
    ).get();

    assertThat(price.getAmount()).isEqualTo(Money.of(CurrencyUnit.EUR, 2.5));
    assertThat(price.valueAsDouble(Biomass.ofKg(3))).isCloseTo(
      0.0075,
      within(1e-12)
    );
  }

  @Test
  void refusesAMissingCurrencyOrMassUnit() {
    final PriceFactory noCurrency = PriceFactory.builder()
      .massUnit("kg")
      .build();
    final PriceFactory noUnit = PriceFactory.builder()
      .currencyCode("EUR")
      .build();

    assertThatThrownBy(() -> resolve(noCurrency, GLOBAL_SCOPE).get())
      .isInstanceOf(NullPointerException.class)
      .hasMessageContaining("currencyCode");
    assertThatThrownBy(() -> resolve(noUnit, GLOBAL_SCOPE).get())
      .isInstanceOf(NullPointerException.class)
      .hasMessageContaining("massUnit");
  }
}
