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

import static com.google.common.base.Preconditions.checkState;
import static java.util.stream.Collectors.joining;

import java.io.IOException;
import java.nio.file.Path;
import ucar.ma2.Array;
import ucar.ma2.InvalidRangeException;
import ucar.nc2.Attribute;
import ucar.nc2.Dimension;
import ucar.nc2.NetcdfFile;
import ucar.nc2.NetcdfFiles;
import ucar.nc2.Variable;
import uk.ac.ox.poseidon.geography.Coordinate;

/**
 * Shared machinery for reading a NetCDF file on a regular latitude/longitude
 * grid, exposing only POSEIDON/JDK types (no {@code ucar.*} types leak out of
 * this class). Reads via the raw, non-"enhanced" CDM API so that
 * {@code _FillValue} substitution is the only conversion applied — CDM's
 * automatic enhancement would also silently apply
 * {@code scale_factor}/{@code add_offset} /unit conversions that aren't wanted
 * here. Subclasses add the shape-specific parts: which variables count as data
 * variables, and how a variable's values are sliced out.
 */
public abstract class AbstractNetCdfGridReader implements AutoCloseable {

  private static final String FILL_VALUE_ATTRIBUTE = "_FillValue";
  private static final double COORDINATE_EPSILON = 1e-6;

  /** The opened NetCDF file backing this reader. */
  protected final NetcdfFile netcdfFile;
  /** The name of the latitude dimension and coordinate variable. */
  protected final String latitudeDimensionName;
  /** The name of the longitude dimension and coordinate variable. */
  protected final String longitudeDimensionName;

  /**
   * @param ncFile                 the NetCDF file to open
   * @param latitudeDimensionName  the name of the latitude dimension/coordinate
   *                               variable
   * @param longitudeDimensionName the name of the longitude
   *                               dimension/coordinate variable
   * @throws RuntimeException if an I/O error occurs
   */
  protected AbstractNetCdfGridReader(
    final Path ncFile,
    final String latitudeDimensionName,
    final String longitudeDimensionName
  ) {
    try {
      this.netcdfFile = NetcdfFiles.open(ncFile.toString());
    } catch (final IOException e) {
      throw new RuntimeException(e);
    }
    this.latitudeDimensionName = latitudeDimensionName;
    this.longitudeDimensionName = longitudeDimensionName;
  }

  /** @return the size of the longitude dimension */
  public int getLonDimensionSize() {
    return findDimension(longitudeDimensionName).getLength();
  }

  /** @return the size of the latitude dimension */
  public int getLatDimensionSize() {
    return findDimension(latitudeDimensionName).getLength();
  }

  /**
   * Longitude coordinate values (ascending, degrees_east), one per longitude
   * cell.
   */
  public double[] getLongitudes() {
    return readDoubles(longitudeDimensionName);
  }

  /**
   * Latitude coordinate values (descending, degrees_north), one per latitude
   * cell.
   */
  public double[] getLatitudes() {
    return readDoubles(latitudeDimensionName);
  }

  /**
   * Validates that this file's grid aligns exactly with the given
   * {@code ModelGrid}, comparing cell <em>centers</em> (via
   * {@link ModelGrid#toCoordinate}) rather than raw envelope/cellsize values,
   * since those disagree at the 1e-7-1e-9 level between an {@code .asc} grid
   * header and a NetCDF {@code geotransform} even for grids that describe the
   * same raster.
   */
  public void checkAlignmentWith(final ModelGrid modelGrid) {
    checkState(
      getLonDimensionSize() == modelGrid.getGridWidth() &&
        getLatDimensionSize() == modelGrid.getGridHeight(),
      "NetCDF grid is %sx%s but ModelGrid is %sx%s",
      getLonDimensionSize(),
      getLatDimensionSize(),
      modelGrid.getGridWidth(),
      modelGrid.getGridHeight()
    );
    final double[] longitudes = getLongitudes();
    final double[] latitudes = getLatitudes();
    for (int lonIndex = 0; lonIndex < longitudes.length; lonIndex++) {
      for (int latIndex = 0; latIndex < latitudes.length; latIndex++) {
        final Coordinate expected = modelGrid.toCoordinate(
          new Cell(lonIndex, latIndex)
        );
        checkState(
          Math.abs(expected.lon - longitudes[lonIndex]) < COORDINATE_EPSILON &&
            Math.abs(expected.lat - latitudes[latIndex]) < COORDINATE_EPSILON,
          "NetCDF cell (lonIndex=%s, latIndex=%s) at (%s, %s) does not align with " +
            "ModelGrid cell (%s, %s) at (%s, %s)",
          lonIndex,
          latIndex,
          longitudes[lonIndex],
          latitudes[latIndex],
          lonIndex,
          latIndex,
          expected.lon,
          expected.lat
        );
      }
    }
  }

  /**
   * Reads a {@code (latitude, longitude)}-shaped (or, with a leading size-1
   * dimension, e.g. a single time slice, shaped
   * {@code (1, latitude, longitude)}) slice of the given variable, reoriented
   * to {@code [longitudeIndex][latitudeIndex]} (i.e. {@code ModelGrid}'s
   * {@code [x][y]} convention), with {@code _FillValue} cells converted to
   * {@link Double#NaN}.
   */
  protected double[][] readAndReorient(
    final Variable variable,
    final int[] origin,
    final int[] shape
  ) {
    final int latDimensionSize = getLatDimensionSize();
    final int lonDimensionSize = getLonDimensionSize();
    final double fillValue = fillValueOf(variable);

    final Array slice;
    try {
      slice = variable.read(origin, shape);
    } catch (final IOException | InvalidRangeException e) {
      throw new RuntimeException(e);
    }

    return reorientGrid(
      slice,
      0,
      fillValue,
      latDimensionSize,
      lonDimensionSize
    );
  }

  /**
   * Reorients one {@code (latitude, longitude)} slice starting at
   * {@code offset} inside {@code array} to
   * {@code [longitudeIndex][latitudeIndex]} (i.e. {@code ModelGrid}'s
   * {@code [x][y]} convention), widening NetCDF numeric values losslessly to
   * {@code double} and converting {@code fillValue} cells to
   * {@link Double#NaN}.
   *
   * @param array            the raw CDM array holding row-major
   *                         {@code (latitude, longitude)} values
   * @param offset           the starting flat element index for this grid
   * @param fillValue        the variable's {@code _FillValue} as a
   *                         {@code double}
   * @param latDimensionSize the length of the latitude dimension
   * @param lonDimensionSize the length of the longitude dimension
   * @return the reoriented {@code [longitudeIndex][latitudeIndex]} array
   */
  protected static double[][] reorientGrid(
    final Array array,
    final int offset,
    final double fillValue,
    final int latDimensionSize,
    final int lonDimensionSize
  ) {
    final double[][] values = new double[lonDimensionSize][latDimensionSize];
    for (int latIndex = 0; latIndex < latDimensionSize; latIndex++) {
      for (int lonIndex = 0; lonIndex < lonDimensionSize; lonIndex++) {
        final double value = array.getDouble(
          offset + latIndex * lonDimensionSize + lonIndex
        );
        values[lonIndex][latIndex] = value == fillValue ? Double.NaN : value;
      }
    }
    return values;
  }

  private double[] readDoubles(final String variableName) {
    final Array array = readVariable(variableName);
    final double[] values = new double[(int) array.getSize()];
    for (int i = 0; i < values.length; i++) {
      values[i] = array.getDouble(i);
    }
    return values;
  }

  /**
   * @param variableName the name of the variable to read
   * @return the variable's full raw content
   * @throws RuntimeException if an I/O error occurs
   */
  protected Array readVariable(final String variableName) {
    return readVariable(findVariable(variableName));
  }

  /**
   * @param variable the variable to read
   * @return the variable's full raw content
   * @throws RuntimeException if an I/O error occurs
   */
  protected static Array readVariable(final Variable variable) {
    try {
      return variable.read();
    } catch (final IOException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * Returns the variable's {@code _FillValue} attribute widened to
   * {@code double}.
   *
   * @param variable the variable whose {@code _FillValue} attribute to read
   * @return the {@code _FillValue} as a {@code double}
   * @throws IllegalStateException if the variable has no {@code _FillValue}
   *                               attribute
   */
  protected static double fillValueOf(final Variable variable) {
    final Attribute attribute = variable.findAttribute(FILL_VALUE_ATTRIBUTE);
    if (attribute == null) {
      throw new IllegalStateException(
        "No %s attribute on variable %s".formatted(
          FILL_VALUE_ATTRIBUTE,
          variable.getFullName()
        )
      );
    }
    return attribute.getNumericValue().doubleValue();
  }

  /**
   * Formats a variable's dimension short names as a parenthesised list for
   * diagnostic messages.
   *
   * @param variable the variable whose dimensions to format
   * @return the formatted dimension list
   */
  protected static String formatDimensionNames(final Variable variable) {
    return variable
      .getDimensions()
      .stream()
      .map(Dimension::getShortName)
      .collect(joining(", ", "(", ")"));
  }

  private Dimension findDimension(final String name) {
    final Dimension dimension = netcdfFile.findDimension(name);
    if (dimension == null) {
      throw new IllegalStateException(
        "No dimension named %s in %s".formatted(name, netcdfFile.getLocation())
      );
    }
    return dimension;
  }

  /**
   * Finds the named variable in the NetCDF file.
   *
   * @param name the name of the variable to find
   * @return the matching variable
   * @throws IllegalStateException if no variable with that name exists
   */
  protected Variable findVariable(final String name) {
    final Variable variable = netcdfFile.findVariable(name);
    if (variable == null) {
      throw new IllegalStateException(
        "No variable named %s in %s".formatted(name, netcdfFile.getLocation())
      );
    }
    return variable;
  }

  /** @throws RuntimeException if an I/O error occurs */
  @Override
  public void close() {
    try {
      netcdfFile.close();
    } catch (final IOException e) {
      throw new RuntimeException(e);
    }
  }
}
