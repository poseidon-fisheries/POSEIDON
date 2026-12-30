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

package uk.ac.ox.poseidon.io.tables;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.io.IOException;
import java.io.Reader;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import tech.tablesaw.api.Table;
import tech.tablesaw.io.csv.CsvReadOptions;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.io.sources.DataSource;

/**
 * A {@link DerivedLevelFactory} that parses a resolved {@link DataSource}'s
 * content as CSV into a {@code tablesaw} {@link Table}, inferring column types
 * (sampling disabled, so the whole file is scanned). There's no separate plain
 * component class here: the produced {@link Table} is returned as-is, with no
 * wrapper type to carry documentation, so this factory carries the behavior doc
 * directly. Built via
 * {@link uk.ac.ox.poseidon.io.tables.Factories#tableFromCsvString(String)}/
 * {@link uk.ac.ox.poseidon.io.tables.Factories#tableFromCsvFile(Factory)}/
 * {@link uk.ac.ox.poseidon.io.tables.Factories#tableFromCsv(Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TableFromCsvFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  Table
> {

  private final Factory<? super S, ? extends DataSource> dataSource;

  @Override
  protected Table newInstance(final S scope) {
    try (final Reader reader = resolve(dataSource, scope).get().getReader()) {
      return Table.read().usingOptions(
        CsvReadOptions.builder(reader).sample(false)
      );
    } catch (final IOException e) {
      throw new RuntimeException(e);
    }
  }
}
