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

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import sim.field.grid.DoubleGrid2D;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.FisheableGrid;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.grids.MutableDoubleGrid;

/**
 * The default {@link BiomassGrid} implementation: a single-species
 * {@link MutableDoubleGrid} that is also directly {@link FisheableGrid}
 * (fishing extracts from and releases into it in place).
 */
@Getter
class DefaultBiomassGrid
  extends MutableDoubleGrid
  implements BiomassGrid, FisheableGrid
{

  private final Species species;
  private final SpeciesIndex speciesIndex;

  public DefaultBiomassGrid(final ModelGrid modelGrid, final Species species) {
    super(modelGrid);
    this.species = species;
    this.speciesIndex = SpeciesIndex.of(species);
  }

  public DefaultBiomassGrid(
    final ModelGrid modelGrid,
    final Species species,
    final double initialValue
  ) {
    super(modelGrid, initialValue);
    this.species = species;
    this.speciesIndex = SpeciesIndex.of(species);
  }

  public DefaultBiomassGrid(
    final ModelGrid modelGrid,
    final Species species,
    final double[][] values
  ) {
    super(modelGrid, values);
    this.species = species;
    this.speciesIndex = SpeciesIndex.of(species);
  }

  public DefaultBiomassGrid(
    final ModelGrid modelGrid,
    final Species species,
    final DoubleGrid2D grid
  ) {
    super(modelGrid, grid);
    this.species = species;
    this.speciesIndex = SpeciesIndex.of(species);
  }

  @Override
  public Biomass getBiomass(final Cell cell) {
    return Biomass.ofKg(getValue(cell));
  }

  @Override
  public void setBiomass(final Cell cell, final double value) {
    setValue(cell, value);
  }

  @Override
  public Fisheable getFisheableCell(final Cell cell) {
    return new FisheableCell(cell);
  }

  /**
   * Sums the values for the grid, ignoring NaN, as they occur in non-habitable
   * cells
   */
  @Override
  public double getSum() {
    double sum = 0.0;
    final int width = field.width;
    final int height = field.height;
    final double[][] a = field.field;
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        final double biomass = a[x][y];
        if (!Double.isNaN(biomass)) {
          sum += biomass;
        }
      }
    }
    return sum;
  }

  /**
   * Extracting takes at most what the cell holds (never over-draws it), and
   * treats {@code NaN} cells as holding no fish without overwriting the
   * {@code NaN}. Releasing rejects any species other than this grid's own, and
   * refuses releasing into a {@code NaN} cell.
   */
  @RequiredArgsConstructor
  class FisheableCell implements Fisheable {

    final Cell cell;

    @Override
    public Bucket availableFish() {
      final double biomassInKg = getValue(cell);
      return Double.isNaN(biomassInKg) || biomassInKg == 0.0
        ? Bucket.empty()
        : Bucket.of(new double[] { biomassInKg }, speciesIndex);
    }

    @Override
    public void release(final Bucket fishToRelease) {
      fishToRelease.forEachBiomassInKg((releasedSpecies, biomassInKg) -> {
        if (!releasedSpecies.equals(species)) {
          throw new IllegalArgumentException(
            "Unable to release %s in a %s grid".formatted(
              releasedSpecies,
              species
            )
          );
        }
        final double currentBiomassInKg = getValue(cell);
        if (Double.isNaN(currentBiomassInKg)) {
          throw new IllegalArgumentException(
            "Cannot release %s into cell %s because the species cannot live there".formatted(
              releasedSpecies,
              cell
            )
          );
        }
        setBiomass(cell, currentBiomassInKg + biomassInKg);
      });
    }

    @Override
    public Bucket extract(final Bucket fishToExtract) {
      final double gridBiomassInKg = getValue(cell);
      final Bucket extracted;
      if (Double.isNaN(gridBiomassInKg)) {
        extracted = Bucket.empty();
      } else {
        final double biomassExtractedInKg = Math.min(
          fishToExtract.getKg(species),
          gridBiomassInKg
        );
        if (biomassExtractedInKg > 0) {
          setValue(cell, gridBiomassInKg - biomassExtractedInKg);
          extracted = Bucket.of(
            new double[] { biomassExtractedInKg },
            speciesIndex
          );
        } else {
          extracted = Bucket.empty();
        }
      }
      return extracted;
    }
  }
}
