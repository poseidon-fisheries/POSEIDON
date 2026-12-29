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

package uk.ac.ox.poseidon.biology.biomass;

import sim.field.grid.DoubleGrid2D;
import uk.ac.ox.poseidon.biology.FisheableGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.MutableGrid;

/**
 * A live, mutable, single-species biomass grid: the grid actually fished
 * against and grown during a simulation. Contrast with
 * {@link ImmutableBiomassGrid}, a read-only snapshot.
 *
 * <p>
 * A biomass of {@code NaN} means that the cell is outside the area where the
 * model places the species: it is land, outside the area modelled, or water
 * where the species can't live. The value doesn't say which. A biomass of 0
 * means that there is none there now, which doesn't say whether the species
 * could live there. Keep the two apart: map windows draw {@code NaN} as
 * transparent and 0 as the lowest colour of the palette.
 *
 * <p>
 * A biomass map never holds a negative or infinite amount: building one with
 * such an amount or writing one with {@link #setBiomass} throws an
 * {@link IllegalArgumentException} naming the species, the cell and the amount.
 * Zero is accepted. Which cells hold {@code NaN} is fixed when the map is
 * built: {@code NaN} is accepted at construction, and {@link #setBiomass}
 * accepts {@code NaN} over {@code NaN}, but refuses writing a number over
 * {@code NaN} or {@code NaN} over a number with an
 * {@link IllegalArgumentException} that also gives what the cell held. Writes
 * directly to the array returned by {@link #getField()} are not checked;
 * POSEIDON's own code makes none, but a GUI user can change a cell from the map
 * or the console's Model tab.
 */
public interface BiomassGrid
  extends SpeciesGrid, MutableGrid<DoubleGrid2D>, FisheableGrid
{
  /** @return the biomass at {@code cell} */
  default Biomass getBiomass(final Cell cell) {
    return Biomass.ofKg(getValue(cell));
  }

  /** Sets the biomass at {@code cell} to {@code biomass}. */
  default void setBiomass(final Cell cell, final Biomass biomass) {
    setBiomass(cell, biomass.asKg());
  }

  /**
   * Sets the biomass at {@code cell}, in kilograms, to {@code biomassInKg}.
   *
   * @throws IllegalArgumentException if {@code biomassInKg} is negative or
   *                                  infinite, or if it would replace a number
   *                                  with {@code NaN} or {@code NaN} with a
   *                                  number
   */
  void setBiomass(final Cell cell, final double biomassInKg);
}
