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

package uk.ac.ox.poseidon.gui.portrayals;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.portrayal.grid.SparseGridPortrayal2D;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.ports.MutablePortGrid;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

/**
 * A {@link SimulationLevelFactory} that portrays a {@link PortGrid} with a port
 * icon per cell.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public final class PortGridPortrayalFactory
  extends SimulationLevelFactory<SparseGridPortrayal2D>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends PortGrid
  > portGrid;

  /**
   * @return a sparse grid portrayal showing {@link #portGrid}'s cells with a
   *         port icon
   */
  @Override
  protected SparseGridPortrayal2D newInstance(
    final SimulationScope<Void> scope
  ) {
    final SparseGridPortrayal2D sparseGridPortrayal2D =
      new SparseGridPortrayal2D();
    final PortGrid grid = resolve(portGrid, scope).get();
    sparseGridPortrayal2D.setField(MutablePortGrid.copyOf(grid).getField());
    sparseGridPortrayal2D.setPortrayalForAll(
      SvgPortrayal.from(getClass().getResourceAsStream("/images/port.svg"))
    );
    return sparseGridPortrayal2D;
  }
}
