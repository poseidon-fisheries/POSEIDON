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

import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import tech.tablesaw.api.Row;

/**
 * Reads a {@link BigMoney} amount off a table {@link Row}, from an amount
 * column and a currency column, keeping every decimal without rounding.
 * Rounding happens only when an amount is charged.
 */
@RequiredArgsConstructor
public class MoneyFromRow implements Function<Row, BigMoney> {

  private final String amountColumnName;
  private final String currencyColumnName;

  @Override
  public BigMoney apply(final Row row) {
    // Reads any numeric column type.
    final double amount = row.getNumber(amountColumnName);
    return BigMoney.of(
      CurrencyUnit.of(row.getString(currencyColumnName)),
      amount
    );
  }
}
