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
import sim.field.grid.DoubleGrid2D;
import sim.field.grid.Grid2D;
import sim.portrayal.LocationWrapper;
import sim.portrayal.grid.FastValueGridPortrayal2D;
import sim.portrayal.grid.ValueGridPortrayal2D;
import sim.portrayal.simple.ValuePortrayal2D;
import sim.util.gui.ColorMap;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.DoubleGrid;
import uk.ac.ox.poseidon.geography.grids.MutableGrid;
import uk.ac.ox.poseidon.gui.palettes.PaletteColorMap;

/**
 * A {@link SimulationLevelFactory} that portrays a {@link DoubleGrid} as a
 * colour-mapped raster, ranged from {@code 0} to the grid's current maximum
 * value. A {@code NaN} cell is transparent and shows the map below, where a
 * cell holding 0 takes the lowest colour of the palette. Subclasses (e.g.
 * {@link DivergingNumberGridPortrayalFactory},
 * {@link NumberGridWithCapacityPortrayalFactory}) override {@link #newColorMap}
 * to change how the colour range is chosen.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class NumberGridPortrayalFactory
  extends SimulationLevelFactory<FastValueGridPortrayal2D>
{

  private final String paletteName;
  private final String valueName;
  private final boolean immutableField;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends DoubleGrid
  > grid;

  /**
   * @return a raster portrayal of {@link #grid}, coloured by
   *         {@link #newColorMap}
   */
  @Override
  protected FastValueGridPortrayal2D newInstance(
    final SimulationScope<Void> scope
  ) {
    final DoubleGrid doubleGrid = resolve(grid, scope).get();
    final FastValueGridPortrayal2D portrayal = numberGridPortrayal(
      valueName,
      immutableField,
      doubleGrid
    );
    portrayal.setMap(newColorMap(scope));
    return portrayal;
  }

  static FastValueGridPortrayal2D numberGridPortrayal(
    final String valueName,
    final boolean immutableField,
    final DoubleGrid grid
  ) {
    final var portrayal = new FastValueGridPortrayal2D(
      valueName,
      immutableField
    );
    portrayal.setPortrayalForAll(
      new ValuePortrayal2D() {
        @Override
        public String getName(final LocationWrapper wrapper) {
          final ValueGridPortrayal2D portrayal =
            (ValueGridPortrayal2D) wrapper.getFieldPortrayal();
          return portrayal.getValueName() + ": " + wrapper.getObject();
        }
      }
    );
    portrayal.setField(toField(grid));
    return portrayal;
  }

  /**
   * @return a {@link PaletteColorMap} for {@link #paletteName}, ranged
   *         {@code [0, grid's max value]}
   */
  protected ColorMap newColorMap(final SimulationScope<Void> scope) {
    return new PaletteColorMap(
      paletteName,
      0,
      resolve(grid, scope).get().getMaximumValue()
    );
  }

  private static Grid2D toField(final DoubleGrid grid) {
    final Grid2D field =
      grid instanceof final MutableGrid<?> mutableGrid
        ? mutableGrid.getField()
        : null;
    return field instanceof DoubleGrid2D ? field : copyOf(grid);
  }

  private static DoubleGrid2D copyOf(final DoubleGrid grid) {
    final int width = grid.getModelGrid().getGridWidth();
    final int height = grid.getModelGrid().getGridHeight();
    final DoubleGrid2D copy = new DoubleGrid2D(width, height);
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        copy.set(x, y, grid.getValue(new Cell(x, y)));
      }
    }
    return copy;
  }
}
