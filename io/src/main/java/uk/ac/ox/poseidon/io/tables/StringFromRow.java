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
import lombok.RequiredArgsConstructor;
import tech.tablesaw.api.Row;

/**
 * A {@link Function} that reads a fixed column's value as a {@link String} from
 * a {@code tablesaw} {@link Row}, as {@link Row#getString(String)} gives it.
 * What a blank cell means is not decided here. A column {@code tablesaw} reads
 * as numbers fails through its own error. Built via
 * {@link Factories#stringFromRow(String)} in this package.
 */
@RequiredArgsConstructor
public class StringFromRow implements Function<Row, String> {

  private final String columnName;

  @Override
  public String apply(final Row row) {
    return row.getString(columnName);
  }
}
