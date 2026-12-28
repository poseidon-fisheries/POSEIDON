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
import sim.field.continuous.Continuous2D;
import sim.portrayal.continuous.ContinuousPortrayal2D;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * Draws the model's {@link Ports} at their points on the coast.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public final class PortsPortrayalFactory
  extends SimulationLevelFactory<ContinuousPortrayal2D>
{

  private final Factory<? super SimulationScope<Void>, ? extends Ports> ports;

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends ModelGrid
  > modelGrid;

  @Override
  protected ContinuousPortrayal2D newInstance(
    final SimulationScope<Void> scope
  ) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Continuous2D field = new Continuous2D(
      1,
      modelGrid.getGridWidth(),
      modelGrid.getGridHeight()
    );
    resolve(ports, scope)
      .get()
      .stream()
      .forEach(port -> field.setObjectLocation(port, port.getPoint()));
    final ContinuousPortrayal2D portrayal = new ContinuousPortrayal2D();
    portrayal.setField(field);
    portrayal.setPortrayalForAll(
      SvgPortrayal.from(getClass().getResourceAsStream("/images/port.svg"))
    );
    return portrayal;
  }
}
