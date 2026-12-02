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

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import com.google.common.collect.ImmutableList;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} counterpart of {@link SteppableTable}, built
 * via {@link Factories#steppableTable(Factory, ReporterFactory[])}. Each column's
 * reporter is asked with no context.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class SteppableTableFactory
  extends SimulationLevelFactory<SteppableTable>
{

  private final Factory<
    ? super SimulationScope<Void>,
    TableDefinition
  > tableDefinition;

  @Singular
  private final ImmutableList<
    ReporterFactory<
      ? super SimulationScope<Void>,
      ? super Void,
      ? super Void,
      ?
    >
  > columns;

  @Override
  protected SteppableTable newInstance(final SimulationScope<Void> scope) {
    return new SteppableTable(
      resolve(tableDefinition, scope).get(),
      columns
        .stream()
        .map(column -> toSupplier(contextualised(scope, column)))
        .toList()
    );
  }
}
