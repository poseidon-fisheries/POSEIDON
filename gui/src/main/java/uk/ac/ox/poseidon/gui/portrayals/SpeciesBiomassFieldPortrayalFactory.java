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
import static uk.ac.ox.poseidon.gui.palettes.PaletteColorMap.LAJOLLA;
import static uk.ac.ox.poseidon.gui.portrayals.NumberGridPortrayalFactory.numberGridPortrayal;
import static uk.ac.ox.poseidon.gui.portrayals.NumberGridWithCapacityPortrayalFactory.capacityColorMap;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.portrayal.grid.FastValueGridPortrayal2D;
import uk.ac.ox.poseidon.biology.biomass.BiomassGrid;
import uk.ac.ox.poseidon.biology.biomass.CarryingCapacityGrid;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} that portrays a single species'
 * {@link BiomassGrid} as a {@link NamedPortrayal}, named after the species and
 * coloured relative to {@link #carryingCapacityGrid}'s maximum. A {@code NaN}
 * cell is transparent and shows the map below, where a cell holding 0 takes the
 * lowest colour of the palette.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class SpeciesBiomassFieldPortrayalFactory
  extends SimulationLevelFactory<NamedPortrayal>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends BiomassGrid
  > biomassGrid;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends CarryingCapacityGrid
  > carryingCapacityGrid;
  private final boolean visible;

  /**
   * @return a named portrayal of {@link #biomassGrid}, labelled with the
   *         species' name and life stage
   */
  @Override
  protected NamedPortrayal newInstance(final SimulationScope<Void> scope) {
    final BiomassGrid biomassGrid = resolve(this.biomassGrid, scope).get();
    final Species species = biomassGrid.getSpecies();
    final String name =
      species.getName() +
      (species.getLifeStage() != null ? " " + species.getLifeStage() : "") +
      " biomass";
    final CarryingCapacityGrid carryingCapacityGrid = resolve(
      this.carryingCapacityGrid,
      scope
    ).get();
    return biomassPortrayal(name, biomassGrid, carryingCapacityGrid, visible);
  }

  static NamedPortrayal biomassPortrayal(
    final String name,
    final BiomassGrid biomassGrid,
    final CarryingCapacityGrid carryingCapacityGrid,
    final boolean visible
  ) {
    final FastValueGridPortrayal2D portrayal = numberGridPortrayal(
      name,
      false,
      biomassGrid
    );
    portrayal.setMap(capacityColorMap(LAJOLLA, carryingCapacityGrid));
    return new NamedPortrayal(name, portrayal, visible);
  }
}
