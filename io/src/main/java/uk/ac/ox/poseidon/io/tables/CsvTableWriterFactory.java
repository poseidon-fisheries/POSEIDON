/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import java.nio.file.Path;
import java.util.function.Supplier;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} counterpart of {@link CsvTableWriter}, built
 * via {@link Factories#csvTableWriter(Factory, Factory, boolean, boolean)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class CsvTableWriterFactory
  extends SimulationLevelFactory<CsvTableWriter>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends Supplier<Table>
  > tableSupplier;
  private final Factory<? super SimulationScope<Void>, ? extends Path> path;
  private final boolean append;
  private final boolean clearAfterWriting;

  @Override
  protected CsvTableWriter newInstance(final SimulationScope<Void> scope) {
    return new CsvTableWriter(
      resolve(tableSupplier, scope).get(),
      resolve(path, scope).get(),
      append,
      clearAfterWriting
    );
  }
}
