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

import static com.google.common.base.Preconditions.checkArgument;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import tech.tablesaw.api.Row;

/**
 * Reads a time of day from a Tablesaw row. A local-time column supplies the
 * value directly; text is parsed in ISO-8601 local-time format. Missing values,
 * malformed text, other column types and times of day with a fractional second
 * are rejected.
 */
@RequiredArgsConstructor
public class TimeOfDayFromRow implements Function<Row, LocalTime> {

  private final String columnName;

  /**
   * @throws IllegalArgumentException if the column has no valid value
   */
  @Override
  public LocalTime apply(final Row row) {
    final Object columnValue = row.getObject(columnName);
    final LocalTime timeOfDay = switch (columnValue) {
      case final LocalTime time -> time;
      case final String text -> parseTimeOfDay(text);
      case null -> throw new IllegalArgumentException(
        "Missing time of day in column '%s'".formatted(columnName)
      );
      default -> throw new IllegalArgumentException(
        "Expected a time of day or text in column '%s'".formatted(columnName)
      );
    };
    checkArgument(
      timeOfDay.getNano() == 0,
      "Time of day %s in column '%s' has a fractional second",
      timeOfDay,
      columnName
    );
    return timeOfDay;
  }

  private LocalTime parseTimeOfDay(final String text) {
    try {
      return LocalTime.parse(text);
    } catch (final DateTimeParseException exception) {
      throw new IllegalArgumentException(
        "Invalid ISO-8601 time of day '%s' in column '%s'".formatted(
          text,
          columnName
        ),
        exception
      );
    }
  }
}
