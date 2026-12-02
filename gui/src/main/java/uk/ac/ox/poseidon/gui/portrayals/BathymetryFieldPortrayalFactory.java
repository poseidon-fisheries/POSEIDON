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

package uk.ac.ox.poseidon.gui.portrayals;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.gui.palettes.PaletteColorMap.OLERON;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.portrayal.FieldPortrayal2D;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;

/**
 * A {@link SimulationLevelFactory} that builds a {@link NamedPortrayal} of
 * the simulation's bathymetry, with a colour range around zero elevation.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class BathymetryFieldPortrayalFactory
  extends SimulationLevelFactory<NamedPortrayal>
{

  private final String name;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends FieldPortrayal2D
  > portrayal;
  private final boolean visible;

  /** @param bathymetricGrid the grid to portray; starts visible */
  public BathymetryFieldPortrayalFactory(
    final Factory<
      ? super SimulationScope<Void>,
      ? extends BathymetricGrid
    > bathymetricGrid
  ) {
    this(bathymetricGrid, true);
  }

  /**
   * @param bathymetricGrid the grid to portray
   * @param visible         whether this layer starts visible
   */
  public BathymetryFieldPortrayalFactory(
    final Factory<
      ? super SimulationScope<Void>,
      ? extends BathymetricGrid
    > bathymetricGrid,
    final boolean visible
  ) {
    name = "Bathymetry";
    portrayal = new DivergingNumberGridPortrayalFactory(
      OLERON,
      "Elevation",
      true,
      bathymetricGrid
    );
    this.visible = visible;
  }

  @Override
  protected NamedPortrayal newInstance(final SimulationScope<Void> scope) {
    return new NamedPortrayal(name, resolve(portrayal, scope).get(), visible);
  }
}
