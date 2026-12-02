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

package uk.ac.ox.poseidon.geography.ports;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableMap.toImmutableMap;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.utils.Pair;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link SimulationLevelFactory} for one (port, coordinate) pair per cell of a
 * resolved collection, in its iteration order, for models that give their ports
 * as cells. Each port's code is what the code reporter gives for its cell,
 * called once per cell, and its name is {@code "Port "} followed by the code;
 * its coordinate is the centre of the cell. A null code is an error, and so are
 * two cells with the same code. There's no separate plain component class here:
 * the produced {@link List} is returned as-is, so this factory carries the
 * behavior doc directly. Built via {@link Factories#portsFromCells(Factory,
 * Factory, ReporterFactory)} in this package; the pairs are typically passed on
 * to {@link Factories#portGrid(Factory, Factory, Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PortsFromCellsFactory
  extends SimulationLevelFactory<List<Pair<Port, Coordinate>>>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends Collection<Cell>
  > cells;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends ModelGrid
  > modelGrid;
  private final ReporterFactory<
    ? super SimulationScope<Void>,
    ? super Void,
    ? super Cell,
    ? extends String
  > code;

  @Override
  protected List<Pair<Port, Coordinate>> newInstance(
    final SimulationScope<Void> scope
  ) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Function<Cell, String> code = contextualised(scope, this.code);
    final ImmutableMap<String, Cell> cellsByCode = resolve(cells, scope)
      .get()
      .stream()
      .collect(
        toImmutableMap(
          cell -> checkNotNull(code.apply(cell), "No port code for %s.", cell),
          cell -> cell
        )
      );
    return cellsByCode
      .entrySet()
      .stream()
      .map(entry ->
        Pair.of(
          new Port(entry.getKey(), "Port " + entry.getKey()),
          modelGrid.toCoordinate(entry.getValue())
        )
      )
      .toList();
  }
}
