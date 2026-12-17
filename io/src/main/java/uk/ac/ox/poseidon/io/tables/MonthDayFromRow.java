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

import java.time.MonthDay;
import java.time.format.DateTimeParseException;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import tech.tablesaw.api.Row;

/**
 * Reads an ISO-8601 month-day ({@code --MM-dd}) from a text column in a
 * Tablesaw row. Missing values, malformed text and other column types are
 * rejected.
 */
@RequiredArgsConstructor
public class MonthDayFromRow implements Function<Row, MonthDay> {

  private final String columnName;

  /**
   * @throws IllegalArgumentException if the column has no valid value
   */
  @Override
  public MonthDay apply(final Row row) {
    final Object columnValue = row.getObject(columnName);
    if (!(columnValue instanceof final String text)) {
      throw new IllegalArgumentException(
        "Expected month-day text in column '%s'".formatted(columnName)
      );
    }
    try {
      return MonthDay.parse(text);
    } catch (final DateTimeParseException exception) {
      throw new IllegalArgumentException(
        "Invalid ISO-8601 month-day '%s' in column '%s'".formatted(
          text,
          columnName
        ),
        exception
      );
    }
  }
}
