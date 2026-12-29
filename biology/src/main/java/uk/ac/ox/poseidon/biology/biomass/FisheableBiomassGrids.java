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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.collect.ImmutableMap.toImmutableMap;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import com.google.common.collect.ImmutableMap;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.FisheableGrid;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedObjects;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * A whole-community {@link FisheableGrid}: one {@link BiomassGrid} per species,
 * indexed by a shared {@link SpeciesIndex} so a {@link Bucket} can be extracted
 * from or released into every species' grid at a cell in one pass, rather than
 * one {@link Fisheable} per species.
 */
public final class FisheableBiomassGrids
  implements
    FisheableGrid,
    SpeciesIndexedObjects<BiomassGrid, FisheableBiomassGrids>
{

  @Getter
  private final SpeciesIndex speciesIndex;

  private final BiomassGrid[] grids;

  /**
   * @param grids the per-species grids; must not contain two grids for the same
   *              species
   */
  public FisheableBiomassGrids(final Collection<? extends BiomassGrid> grids) {
    final ImmutableMap<Species, ? extends BiomassGrid> gridMap = grids
      .stream()
      .collect(toImmutableMap(BiomassGrid::getSpecies, identity()));
    if (gridMap.size() != grids.size()) throw new IllegalArgumentException(
      "Duplicate species %s found in collection of biomass grids: %s".formatted(
        grids
          .stream()
          .map(BiomassGrid::getSpecies)
          .collect(groupingBy(Function.identity(), counting()))
          .entrySet()
          .stream()
          .filter(e -> e.getValue() > 1)
          .map(Map.Entry::getKey)
          .collect(Collectors.toSet()),
        grids
      )
    );
    this.speciesIndex = SpeciesIndex.of(gridMap.keySet());
    this.grids = new BiomassGrid[gridMap.size()];
    speciesIndex
      .asMap()
      .forEach((species, index) -> this.grids[index] = gridMap.get(species));
  }

  private FisheableBiomassGrids(
    final BiomassGrid[] grids,
    final SpeciesIndex speciesIndex
  ) {
    checkArgument(
      grids.length == speciesIndex.size(),
      "Grid array length must match species index size"
    );
    this.speciesIndex = speciesIndex;
    this.grids = grids;
  }

  @Override
  public Fisheable getFisheableCell(final Cell cell) {
    return new FisheableCell(cell);
  }

  /**
   * Extracting and releasing act on every species' grid at this cell at once,
   * indexed by {@link #speciesIndex}; extracting never over-draws a species'
   * grid and treats {@code NaN} cells as holding no fish without overwriting
   * the {@code NaN}. Releasing throws for a species with no backing grid or
   * into a cell holding {@code NaN} for that species.
   */
  @RequiredArgsConstructor
  class FisheableCell implements Fisheable {

    private final Cell cell;

    @Override
    public Bucket extract(final Bucket fishToExtract) {
      final double[] biomassesExtractedInKg = speciesIndex.newDoubleArray();
      fishToExtract.forEachWithIndex(speciesIndex, (biomassInKg, i) ->
        extractBiomass(i, biomassInKg, biomassesExtractedInKg)
      );
      return Bucket.of(biomassesExtractedInKg, speciesIndex);
    }

    private void extractBiomass(
      final int gridIndex,
      final double biomassToExtractInKg,
      final double[] biomassesExtractedInKg
    ) {
      final BiomassGrid grid = grids[gridIndex];
      final double currentBiomassInKg = grid.getValue(cell);
      if (!Double.isNaN(currentBiomassInKg)) {
        final double extractedBiomassInKg = Math.min(
          biomassToExtractInKg,
          currentBiomassInKg
        );
        biomassesExtractedInKg[gridIndex] = extractedBiomassInKg;
        grid.setBiomass(cell, currentBiomassInKg - extractedBiomassInKg);
      }
    }

    @Override
    public Bucket availableFish() {
      final double[] biomassesInKg = new double[speciesIndex.size()];
      for (int i = 0; i < grids.length; i++) {
        final double cellBiomassInKg = grids[i].getValue(cell);
        biomassesInKg[i] = Double.isNaN(cellBiomassInKg)
          ? 0.0
          : cellBiomassInKg;
      }
      return Bucket.of(biomassesInKg, speciesIndex);
    }

    @Override
    public void release(@NonNull final Bucket fishToRelease) {
      fishToRelease.forEachWithIndex(
        speciesIndex,
        (biomassInKg, i) -> {
          final BiomassGrid grid = grids[i];
          final double currentBiomassInKg = grid.getValue(cell);
          if (Double.isNaN(currentBiomassInKg)) {
            throw new IllegalArgumentException(
              "Cannot release %s into cell %s because the species cannot live there".formatted(
                speciesIndex.speciesAt(i),
                cell
              )
            );
          }
          grid.setBiomass(cell, currentBiomassInKg + biomassInKg);
        },
        (species, biomassInKg) -> {
          throw new IllegalArgumentException(
            "No grid available to release %s.".formatted(species)
          );
        }
      );
    }
  }

  @Override
  public BiomassGrid get(final int index) {
    return grids[index];
  }

  @Override
  public FisheableBiomassGrids newInstance(final BiomassGrid[] values) {
    return new FisheableBiomassGrids(values, speciesIndex);
  }

  @Override
  public BiomassGrid[] newArray(final int size) {
    return new BiomassGrid[size];
  }
}
