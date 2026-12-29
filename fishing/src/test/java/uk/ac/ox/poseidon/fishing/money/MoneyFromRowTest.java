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

package uk.ac.ox.poseidon.fishing.money;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.IntColumn;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;

final class MoneyFromRowTest {

  @Test
  void readsTheAmountAndCurrencyFromTheNamedColumns() {
    final Table table = Table.create(
      DoubleColumn.create("value", 2.5015, 4.0),
      StringColumn.create("unit", "EUR", "USD")
    );

    final MoneyFromRow money = new MoneyFromRow("value", "unit");

    assertThat(money.apply(table.row(0))).isEqualTo(
      BigMoney.of(CurrencyUnit.EUR, 2.5015)
    );
    assertThat(money.apply(table.row(1))).isEqualTo(
      BigMoney.of(CurrencyUnit.USD, 4.0)
    );
  }

  @Test
  void readsAnIntegerAmount() {
    final Table table = Table.create(
      IntColumn.create("price", 4, 7),
      StringColumn.create("currency", "EUR", "USD")
    );

    final var money = resolve(
      Factories.moneyFromRow("price", "currency"),
      GLOBAL_SCOPE
    ).get();

    assertThat(money.apply(table.row(0))).isEqualTo(
      BigMoney.of(CurrencyUnit.EUR, 4.0)
    );
  }
}
