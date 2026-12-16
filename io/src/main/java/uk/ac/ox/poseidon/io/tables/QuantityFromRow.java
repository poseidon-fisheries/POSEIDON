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

package uk.ac.ox.poseidon.io.tables;

import java.util.function.Function;
import javax.measure.Quantity;
import javax.measure.Unit;
import lombok.RequiredArgsConstructor;
import tech.tablesaw.api.Row;
import tech.units.indriya.quantity.Quantities;

/**
 * Reads a numeric column as a quantity in a fixed unit. The factory validates
 * the unit and its dimension when it builds the reader.
 *
 * @param <Q> the quantity type
 */
@RequiredArgsConstructor
public class QuantityFromRow<Q extends Quantity<Q>> implements
  Function<Row, Quantity<Q>> {

  private final String columnName;
  private final Unit<Q> unit;

  @Override
  public Quantity<Q> apply(final Row row) {
    // Reads any numeric column type.
    return Quantities.getQuantity(row.getNumber(columnName), unit);
  }
}
