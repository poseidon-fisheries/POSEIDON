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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ucar.ma2.Array;
import ucar.ma2.DataType;
import ucar.nc2.Attribute;
import ucar.nc2.Dimension;
import ucar.nc2.write.NetcdfFormatWriter;
import uk.ac.ox.poseidon.geography.Envelope;

class StaticNetCdfGridReaderTest {

  private static final float FILL_VALUE = -1f;

  @TempDir
  private Path tempDir;

  private Path fixture;

  @BeforeEach
  void setUp() throws IOException {
    fixture = tempDir.resolve("fixture.nc");
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(fixture.toString());
    final Dimension latDim = writerBuilder.addDimension("latitude", 2);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 3);

    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder.addVariable("crs", DataType.INT, List.of());
    writerBuilder
      .addVariable("mpa_4", DataType.FLOAT, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));
    writerBuilder
      .addVariable("mpa_5", DataType.FLOAT, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));

    try (NetcdfFormatWriter writer = writerBuilder.build()) {
      writer.write(
        "latitude",
        Array.makeFromJavaArray(new double[] { 5.0, 4.0 })
      );
      writer.write(
        "longitude",
        Array.makeFromJavaArray(new double[] { 10.0, 20.0, 30.0 })
      );
      writer.write(
        "crs",
        Array.factory(DataType.INT, new int[0], new int[] { 0 })
      );
      writer.write(
        "mpa_4",
        Array.makeFromJavaArray(new float[][] {
          { 0f, 1f, FILL_VALUE },
          { 1f, 0f, 0f }
        })
      );
      writer.write(
        "mpa_5",
        Array.makeFromJavaArray(new float[][] {
          { 1f, 1f, 1f },
          { 0f, 0f, 0f }
        })
      );
    } catch (final ucar.ma2.InvalidRangeException e) {
      throw new RuntimeException(e);
    }
  }

  private StaticNetCdfGridReader openReader() {
    return new StaticNetCdfGridReader(fixture, "latitude", "longitude");
  }

  @Test
  void dataVariableNamesExcludeCoordinateAndCrsVariables() {
    try (StaticNetCdfGridReader reader = openReader()) {
      assertThat(reader.getDataVariableNames()).containsExactlyInAnyOrder(
        "mpa_4",
        "mpa_5"
      );
    }
  }

  @Test
  void readGridIsReorientedToLonByLatWithFillConvertedToNaN() {
    try (StaticNetCdfGridReader reader = openReader()) {
      final double[][] grid = reader.readGrid("mpa_4");

      // written as [lat][lon] = {{0,1,FILL},{1,0,0}}; expect [lon][lat]
      assertThat(grid[0][0]).isEqualTo(0.0);
      assertThat(grid[1][0]).isEqualTo(1.0);
      assertThat(grid[2][0]).isNaN();
      assertThat(grid[0][1]).isEqualTo(1.0);
      assertThat(grid[1][1]).isEqualTo(0.0);
      assertThat(grid[2][1]).isEqualTo(0.0);

      final double[][] otherGrid = reader.readGrid("mpa_5");
      assertThat(otherGrid[0][0]).isEqualTo(1.0);
      assertThat(otherGrid[0][1]).isEqualTo(0.0);
    }
  }

  @Test
  void dimensionNamesAreConfigurable() throws IOException {
    final Path renamedFixture = tempDir.resolve("renamed.nc");
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(renamedFixture.toString());
    final Dimension latDim = writerBuilder.addDimension("y", 1);
    final Dimension lonDim = writerBuilder.addDimension("x", 1);
    writerBuilder.addVariable("y", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("x", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("VAR", DataType.FLOAT, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));
    try (NetcdfFormatWriter writer = writerBuilder.build()) {
      writer.write("y", Array.makeFromJavaArray(new double[] { 1.0 }));
      writer.write("x", Array.makeFromJavaArray(new double[] { 2.0 }));
      writer.write("VAR", Array.makeFromJavaArray(new float[][] { { 42f } }));
    } catch (final ucar.ma2.InvalidRangeException e) {
      throw new RuntimeException(e);
    }

    try (
      StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        renamedFixture,
        "y",
        "x"
      )
    ) {
      assertThat(reader.getDataVariableNames()).containsExactly("VAR");
      assertThat(reader.readGrid("VAR")[0][0]).isEqualTo(42.0);
    }
  }

  @Test
  void timeLatLonVariableIsNotConsideredAStaticGrid() throws IOException {
    final Path fileWithTimeVariable = tempDir.resolve("with-time.nc");
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(fileWithTimeVariable.toString());
    final Dimension timeDim = writerBuilder.addDimension("time", 1);
    final Dimension latDim = writerBuilder.addDimension("latitude", 1);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 1);
    writerBuilder.addVariable("time", DataType.DOUBLE, List.of(timeDim));
    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("TIMEVAR", DataType.FLOAT, List.of(timeDim, latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));
    writerBuilder.build().close();

    try (
      StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        fileWithTimeVariable,
        "latitude",
        "longitude"
      )
    ) {
      assertThat(reader.getDataVariableNames()).isEmpty();
    }
  }

  @Test
  void aModelGridWithTheSameCellCentresIsAligned() {
    final ModelGrid modelGrid = ModelGrid.create(
      3,
      2,
      new Envelope(5, 35, 3.5, 5.5)
    );

    try (StaticNetCdfGridReader reader = openReader()) {
      assertThatCode(() ->
        reader.checkAlignmentWith(modelGrid)
      ).doesNotThrowAnyException();
    }
  }

  @Test
  void aModelGridOfAnotherSizeIsNotAligned() {
    final ModelGrid wider = ModelGrid.create(
      4,
      2,
      new Envelope(5, 45, 3.5, 5.5)
    );
    final ModelGrid higher = ModelGrid.create(
      3,
      3,
      new Envelope(5, 35, 2.5, 5.5)
    );

    try (StaticNetCdfGridReader reader = openReader()) {
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.checkAlignmentWith(wider))
        .withMessageContaining("3x2 but ModelGrid is 4x2");
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.checkAlignmentWith(higher))
        .withMessageContaining("3x2 but ModelGrid is 3x3");
    }
  }

  @Test
  void aModelGridWhoseCellCentresAreOffsetIsNotAligned() {
    final ModelGrid eastish = ModelGrid.create(
      3,
      2,
      new Envelope(5.001, 35.001, 3.5, 5.5)
    );
    final ModelGrid northish = ModelGrid.create(
      3,
      2,
      new Envelope(5, 35, 3.501, 5.501)
    );

    try (StaticNetCdfGridReader reader = openReader()) {
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.checkAlignmentWith(eastish))
        .withMessageContaining("does not align");
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.checkAlignmentWith(northish))
        .withMessageContaining("does not align");
    }
  }

  @Test
  void readGridReadsSignedByteWithFillValueMinus128() throws IOException {
    final Path byteFixture = tempDir.resolve("byte.nc");
    final byte byteFillValue = -128;
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(byteFixture.toString());
    final Dimension latDim = writerBuilder.addDimension("latitude", 1);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 3);
    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("MASK", DataType.BYTE, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", byteFillValue));
    try (final NetcdfFormatWriter writer = writerBuilder.build()) {
      writer.write("latitude", Array.makeFromJavaArray(new double[] { 1.0 }));
      writer.write(
        "longitude",
        Array.makeFromJavaArray(new double[] { 1.0, 2.0, 3.0 })
      );
      writer.write(
        "MASK",
        Array.makeFromJavaArray(new byte[][] { { 0, 1, byteFillValue } })
      );
    } catch (final ucar.ma2.InvalidRangeException e) {
      throw new RuntimeException(e);
    }

    try (
      final StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        byteFixture,
        "latitude",
        "longitude"
      )
    ) {
      final double[][] grid = reader.readGrid("MASK");
      assertThat(grid[0][0]).isEqualTo(0.0);
      assertThat(grid[1][0]).isEqualTo(1.0);
      assertThat(grid[2][0]).isNaN();
    }
  }

  @Test
  void readGridReadsIntValuesWithoutFloatRounding() throws IOException {
    final Path intFixture = tempDir.resolve("int.nc");
    final int intFillValue = -2_147_483_647;
    final int valueAboveFloatPrecision = 16_777_217;
    final int valueBelowFillValue = -2_147_483_648;
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(intFixture.toString());
    final Dimension latDim = writerBuilder.addDimension("latitude", 2);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 2);
    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("COUNTS", DataType.INT, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", intFillValue));
    try (final NetcdfFormatWriter writer = writerBuilder.build()) {
      writer.write(
        "latitude",
        Array.makeFromJavaArray(new double[] { 2.0, 1.0 })
      );
      writer.write(
        "longitude",
        Array.makeFromJavaArray(new double[] { 1.0, 2.0 })
      );
      writer.write(
        "COUNTS",
        Array.makeFromJavaArray(new int[][] {
          { valueAboveFloatPrecision, intFillValue },
          { valueBelowFillValue, intFillValue + 1 }
        })
      );
    } catch (final ucar.ma2.InvalidRangeException e) {
      throw new RuntimeException(e);
    }

    try (
      final StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        intFixture,
        "latitude",
        "longitude"
      )
    ) {
      final double[][] grid = reader.readGrid("COUNTS");
      assertThat(grid[0][0]).isEqualTo(valueAboveFloatPrecision);
      assertThat(grid[1][0]).isNaN();
      assertThat(grid[0][1]).isEqualTo(valueBelowFillValue);
      assertThat(grid[1][1]).isEqualTo(intFillValue + 1);
    }
  }

  @Test
  void readGridReadsDoubleValuesAndTerraDefaultFillValue() throws IOException {
    final Path doubleFixture = tempDir.resolve("double.nc");
    final double doubleFillValue = -Double.MAX_VALUE;
    final double valueBelowFloatMin = -1e300;
    final double highPrecisionValue = 1.0000000000000002;
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(doubleFixture.toString());
    final Dimension latDim = writerBuilder.addDimension("latitude", 1);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 3);
    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("VALUES", DataType.DOUBLE, List.of(latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", doubleFillValue));
    try (final NetcdfFormatWriter writer = writerBuilder.build()) {
      writer.write("latitude", Array.makeFromJavaArray(new double[] { 1.0 }));
      writer.write(
        "longitude",
        Array.makeFromJavaArray(new double[] { 1.0, 2.0, 3.0 })
      );
      writer.write(
        "VALUES",
        Array.makeFromJavaArray(new double[][] {
          { valueBelowFloatMin, highPrecisionValue, doubleFillValue }
        })
      );
    } catch (final ucar.ma2.InvalidRangeException e) {
      throw new RuntimeException(e);
    }

    try (
      final StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        doubleFixture,
        "latitude",
        "longitude"
      )
    ) {
      final double[][] grid = reader.readGrid("VALUES");
      assertThat(grid[0][0]).isEqualTo(valueBelowFloatMin);
      assertThat(grid[1][0]).isEqualTo(highPrecisionValue);
      assertThat(grid[2][0]).isNaN();
    }
  }

  @Test
  void readGridRejectsVariablesWithWrongDimensions() throws IOException {
    final Path wrongShapeFixture = tempDir.resolve("wrong-shape.nc");
    final NetcdfFormatWriter.Builder writerBuilder =
      NetcdfFormatWriter.createNewNetcdf3(wrongShapeFixture.toString());
    final Dimension timeDim = writerBuilder.addDimension("time", 1);
    final Dimension latDim = writerBuilder.addDimension("latitude", 2);
    final Dimension lonDim = writerBuilder.addDimension("longitude", 2);
    writerBuilder.addVariable("time", DataType.DOUBLE, List.of(timeDim));
    writerBuilder.addVariable("latitude", DataType.DOUBLE, List.of(latDim));
    writerBuilder.addVariable("longitude", DataType.DOUBLE, List.of(lonDim));
    writerBuilder
      .addVariable("TRANSPOSED", DataType.FLOAT, List.of(lonDim, latDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));
    writerBuilder
      .addVariable("TIMEVAR", DataType.FLOAT, List.of(timeDim, latDim, lonDim))
      .addAttribute(new Attribute("_FillValue", FILL_VALUE));
    writerBuilder.build().close();

    try (
      final StaticNetCdfGridReader reader = new StaticNetCdfGridReader(
        wrongShapeFixture,
        "latitude",
        "longitude"
      )
    ) {
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.readGrid("TRANSPOSED"))
        .withMessageContaining("TRANSPOSED")
        .withMessageContaining("longitude")
        .withMessageContaining("latitude");
      assertThatIllegalStateException()
        .isThrownBy(() -> reader.readGrid("TIMEVAR"))
        .withMessageContaining("TIMEVAR")
        .withMessageContaining("time");
    }
  }
}
