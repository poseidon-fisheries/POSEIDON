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

package uk.ac.ox.poseidon.biology.biomass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class DefaultBiomassGridTest {

  private static final Species COD = new Species("COD", null, "Cod");
  private static final Cell CELL = new Cell(0, 0);
  private final ModelGrid modelGrid = ModelGrid.create(
    2,
    2,
    new Envelope(0, 2, 0, 2)
  );

  @Test
  void sumIncludesAllRowsAndColumnsAndIgnoresExcludedCells() {
    final BiomassGrid grid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      new double[][] { { 2, Double.NaN }, { 5, 7 } }
    );

    assertThat(grid.getSum()).isEqualTo(14);
  }

  @Test
  void sumOfAnEntirelyExcludedGridIsZero() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, Double.NaN);

    assertThat(grid.getSum()).isZero();
  }

  @Test
  void releasedBiomassBecomesAvailableAtTheSelectedCell() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, 8);
    final Fisheable cell = grid.getFisheableCell(CELL);

    cell.release(Bucket.of(COD, 3));

    assertThat(cell.availableFish().getKg(COD)).isEqualTo(11);
    assertThat(cell.availableFish().getSpecies()).containsExactly(COD);
    assertThat(grid.getValue(CELL)).isEqualTo(11);
    assertThat(grid.getValue(new Cell(1, 0))).isEqualTo(8);
  }

  @Test
  void releaseRejectsAnotherSpeciesWithoutChangingBiomass() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, 8);
    final Species haddock = new Species("HAD", null, "Haddock");

    assertThatIllegalArgumentException().isThrownBy(() ->
      grid.getFisheableCell(CELL).release(Bucket.of(haddock, 3))
    );
    assertThat(grid.getValue(CELL)).isEqualTo(8);
  }

  @Test
  void quantitySetterUpdatesBiomassAtTheSelectedCell() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD);

    grid.setBiomass(CELL, Biomass.ofKg(12));

    assertThat(grid.getBiomass(CELL).asKg()).isEqualTo(12);
    assertThat(grid.getValue(new Cell(1, 0))).isZero();
  }

  @Test
  void nanCellIsEmptyWhenLookedAtOrExtractedAndKeepsNaN() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, Double.NaN);
    final Fisheable cell = grid.getFisheableCell(CELL);

    assertThat(cell.availableFish()).isSameAs(Bucket.empty());
    assertThat(cell.extract(Bucket.of(COD, 5))).isSameAs(Bucket.empty());
    assertThat(grid.getValue(CELL)).isNaN();
  }

  @Test
  void releaseIntoNaNCellIsRefusedNamingSpeciesAndCell() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, Double.NaN);
    final Fisheable cell = grid.getFisheableCell(CELL);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> cell.release(Bucket.of(COD, 3)))
      .withMessageContaining(COD.toString())
      .withMessageContaining(CELL.toString());
    assertThat(grid.getValue(CELL)).isNaN();
  }

  @ParameterizedTest
  @ValueSource(
    doubles = { -1.0, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }
  )
  void constructorWithInitialBiomassPerCellRefusesNegativeOrInfiniteAmount(
    final double invalidBiomassInKg
  ) {
    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        new DefaultBiomassGrid(modelGrid, COD, invalidBiomassInKg)
      )
      .withMessageContaining(COD.toString())
      .withMessageContaining("cell")
      .withMessageContaining(Double.toString(invalidBiomassInKg));
  }

  @ParameterizedTest
  @ValueSource(
    doubles = { -1.0, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }
  )
  void constructorWithInitialBiomassesRefusesNegativeOrInfiniteAmount(
    final double invalidBiomassInKg
  ) {
    final double[][] initialBiomassesInKg = {
      { 1.0, 2.0 },
      { invalidBiomassInKg, 4.0 }
    };

    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        new DefaultBiomassGrid(modelGrid, COD, initialBiomassesInKg)
      )
      .withMessageContaining(COD.toString())
      .withMessageContaining(new Cell(1, 0).toString())
      .withMessageContaining(Double.toString(invalidBiomassInKg));
  }

  @Test
  void constructorsAcceptZeroAndNaN() {
    final DefaultBiomassGrid zeroGrid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      0.0
    );
    final DefaultBiomassGrid nanGrid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      Double.NaN
    );
    final DefaultBiomassGrid mixedGrid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      new double[][] { { 0.0, Double.NaN }, { Double.NaN, 5.0 } }
    );

    assertThat(zeroGrid.getValue(CELL)).isZero();
    assertThat(nanGrid.getValue(CELL)).isNaN();
    assertThat(mixedGrid.getValue(CELL)).isZero();
    assertThat(mixedGrid.getValue(new Cell(0, 1))).isNaN();
  }

  @ParameterizedTest
  @ValueSource(
    doubles = { -1.0, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }
  )
  void setBiomassRefusesNegativeOrInfiniteAmount(
    final double invalidBiomassInKg
  ) {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, 5.0);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> grid.setBiomass(CELL, invalidBiomassInKg))
      .withMessageContaining(COD.toString())
      .withMessageContaining(CELL.toString())
      .withMessageContaining(Double.toString(invalidBiomassInKg));
    assertThat(grid.getValue(CELL)).isEqualTo(5.0);
  }

  @Test
  void setBiomassRefusesNaNOverNumberNamingSpeciesCellAndPreviousAmount() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, 5.0);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> grid.setBiomass(CELL, Double.NaN))
      .withMessageContaining(COD.toString())
      .withMessageContaining(CELL.toString())
      .withMessageContaining("NaN")
      .withMessageContaining("5.0");
    assertThat(grid.getValue(CELL)).isEqualTo(5.0);
  }

  @Test
  void setBiomassRefusesNumberOverNaNNamingSpeciesCellAmountAndNaN() {
    final BiomassGrid grid = new DefaultBiomassGrid(modelGrid, COD, Double.NaN);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> grid.setBiomass(CELL, 5.0))
      .withMessageContaining(COD.toString())
      .withMessageContaining(CELL.toString())
      .withMessageContaining("5.0")
      .withMessageContaining("NaN");
    assertThat(grid.getValue(CELL)).isNaN();
  }

  @Test
  void setBiomassAcceptsZeroOverNumberAndNaNOverNaN() {
    final BiomassGrid numberGrid = new DefaultBiomassGrid(modelGrid, COD, 5.0);
    final BiomassGrid nanGrid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      Double.NaN
    );

    numberGrid.setBiomass(CELL, 0.0);
    nanGrid.setBiomass(CELL, Double.NaN);

    assertThat(numberGrid.getValue(CELL)).isZero();
    assertThat(nanGrid.getValue(CELL)).isNaN();
  }
}
