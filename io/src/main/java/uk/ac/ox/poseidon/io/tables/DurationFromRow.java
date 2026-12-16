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

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import tech.tablesaw.api.Row;

/**
 * Reads a numeric column as a duration rounded to the nearest second. Days
 * count as 24 hours. The factory rejects other estimated units when it builds
 * the reader.
 */
@RequiredArgsConstructor
public class DurationFromRow implements Function<Row, Duration> {

  private final String columnName;
  private final ChronoUnit timeUnit;

  @Override
  public Duration apply(final Row row) {
    // Reads any numeric column type.
    final double columnValue = row.getNumber(columnName);
    final double durationInSeconds =
      (columnValue * timeUnit.getDuration().toNanos()) / 1_000_000_000.0;
    return Duration.ofSeconds(Math.round(durationInSeconds));
  }
}
