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

package uk.ac.ox.poseidon.geography.grids;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.grids.AscFiles.rowsFromNorth;
import static uk.ac.ox.poseidon.geography.grids.AscFiles.write;
import static uk.ac.ox.poseidon.geography.grids.AscFiles.writeFixture;
import static uk.ac.ox.poseidon.geography.grids.Factories.cellSetFromGridFile;
import static uk.ac.ox.poseidon.geography.grids.Factories.modelGridFromGridFile;

import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.Envelope;

class CellSetFromGridFileFactoryTest {

  @TempDir
  private Path tempDir;

  /**
   * The fixture's own grid: 3 by 2 cells from 10°E to 13°E and 40°N to 42°N.
   */
  private static final ModelGrid FIXTURE_GRID = ModelGrid.create(
    3,
    2,
    new Envelope(10, 13, 40, 42)
  );

  private static Set<Cell> cellsWith(
    final Path file,
    final ModelGrid modelGrid,
    final double includedValue
  ) {
    return resolve(
      cellSetFromGridFile(globally(file), globally(modelGrid), includedValue),
      Scope.GLOBAL_SCOPE
    ).get();
  }

  private static Set<Cell> cellsWith(
    final Path file,
    final double includedValue
  ) {
    return cellsWith(file, FIXTURE_GRID, includedValue);
  }

  @Test
  void cellsAreTheFilesColumnsAndRowsFromTheNorth() {
    final Path file = writeFixture(tempDir, "fixture.asc");
    assertThat(cellsWith(file, 2)).containsExactly(new Cell(1, 0));
    assertThat(cellsWith(file, 4)).containsExactly(new Cell(0, 1));
  }

  @Test
  void everyCellWithTheValueIsIncluded() {
    final Path file = AscFiles.write(
      tempDir.resolve("two_values.asc"),
      10,
      40,
      1,
      new double[][] { { 0, 1, 0 }, { 1, 0, 1 } }
    );
    assertThat(cellsWith(file, 0)).containsExactlyInAnyOrder(
      new Cell(0, 0),
      new Cell(2, 0),
      new Cell(1, 1)
    );
  }

  @Test
  void noCellIsIncludedWhenNoneHasTheValue() {
    assertThat(cellsWith(writeFixture(tempDir, "fixture.asc"), 7)).isEmpty();
  }

  @Test
  void cellsMatchTheModelGridBuiltFromAFileWithTheSameHeader() {
    // How NW Med builds its active cells: the model grid from one file, the
    // cell set from another with the same header. A cell from the set must be
    // where its value is.
    final Path file = writeFixture(tempDir, "fixture.asc");
    final ModelGrid modelGrid = resolve(
      modelGridFromGridFile(globally(file)),
      Scope.GLOBAL_SCOPE
    ).get();
    final Cell cellWithTwo = cellsWith(file, modelGrid, 2).iterator().next();
    assertThat(modelGrid.toCoordinate(cellWithTwo)).isEqualTo(
      new Coordinate(11.5, 41.5)
    );
  }

  @Test
  void aFileWithOtherColumnsOrRowsFails() {
    final Path file = writeFixture(tempDir, "fixture.asc");
    final ModelGrid wider = ModelGrid.create(
      4,
      2,
      new Envelope(10, 14, 40, 42)
    );
    assertThatThrownBy(() -> cellsWith(file, wider, 2))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(
        "has 3 columns and 2 rows, but the model grid has 4 and 2"
      );
    final ModelGrid taller = ModelGrid.create(
      3,
      3,
      new Envelope(10, 13, 39, 42)
    );
    assertThatThrownBy(() -> cellsWith(file, taller, 2)).isInstanceOf(
      IllegalArgumentException.class
    );
  }

  @Test
  void aFileOffsetFromTheModelGridFails() {
    // Same size, but a fiftieth of a cell east, then half a cell north
    final Path file = writeFixture(tempDir, "fixture.asc");
    final ModelGrid east = ModelGrid.create(
      3,
      2,
      new Envelope(10.02, 13.02, 40, 42)
    );
    assertThatThrownBy(() -> cellsWith(file, east, 2))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("but the model grid covers");
    final ModelGrid north = ModelGrid.create(
      3,
      2,
      new Envelope(10, 13, 40.5, 42.5)
    );
    assertThatThrownBy(() -> cellsWith(file, north, 2)).isInstanceOf(
      IllegalArgumentException.class
    );
  }

  @Test
  void anExtentWithinAHundredthOfACellIsTheSame() {
    // As when the same header is printed with less precision
    final Path file = writeFixture(tempDir, "fixture.asc");
    final ModelGrid nearly = ModelGrid.create(
      3,
      2,
      new Envelope(10.005, 13.005, 39.995, 41.995)
    );
    assertThat(cellsWith(file, nearly, 2)).containsExactly(new Cell(1, 0));
  }

  @Test
  void aPathThatIsNotAFileFails() {
    final Path missing = tempDir.resolve("missing.asc");
    assertThatThrownBy(() -> cellsWith(missing, 0))
      .isInstanceOf(RuntimeException.class)
      .hasMessageContaining("does not point to a file");
  }

  @Test
  void theToleranceScalesWithTheSizeOfTheCells() {
    // Four-degree cells: a hundredth of a cell is 0.04°, so 0.03° is the same
    final Path file = write(
      tempDir.resolve("large.asc"),
      10,
      40,
      4,
      rowsFromNorth()
    );
    final ModelGrid eastish = ModelGrid.create(
      3,
      2,
      new Envelope(10.03, 22.03, 40, 48)
    );
    final ModelGrid northish = ModelGrid.create(
      3,
      2,
      new Envelope(10, 22, 40.03, 48.03)
    );

    assertThat(cellsWith(file, eastish, 2)).containsExactly(new Cell(1, 0));
    assertThat(cellsWith(file, northish, 2)).containsExactly(new Cell(1, 0));
  }
}
