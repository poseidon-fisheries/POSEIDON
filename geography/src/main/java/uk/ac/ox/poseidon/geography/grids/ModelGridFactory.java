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

package uk.ac.ox.poseidon.geography.grids;

import static com.google.common.base.Preconditions.checkState;
import static com.google.common.math.DoubleMath.isMathematicalInteger;
import static lombok.AccessLevel.PACKAGE;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Envelope;

/**
 * A {@link GlobalLevelFactory} for a {@link ModelGrid} covering a fixed
 * geographic bounding box, divided into cells of a fixed resolution (both
 * dimensions must divide evenly into the resolution). Built via
 * {@link Factories#modelGrid(double, double, double, double, double)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ModelGridFactory extends GlobalLevelFactory<ModelGrid> {

  private final double resolutionInDegrees;
  private final double westLongitude;
  private final double eastLongitude;
  private final double southLatitude;
  private final double northLatitude;

  /**
   * @throws IllegalStateException if {@code westLongitude} isn't less than
   *                               {@code eastLongitude}, or if the width or
   *                               height (in degrees) isn't an exact multiple
   *                               of {@code resolutionInDegrees}
   */
  @Override
  protected ModelGrid newInstance(final Scope scope) {
    // A grid crossing the antimeridian would otherwise get a negative width.
    checkState(
      westLongitude < eastLongitude,
      "West longitude %s is not less than east longitude %s. A grid " +
        "crossing the antimeridian needs longitudes past 180 (e.g. 170 to " +
        "190).",
      westLongitude,
      eastLongitude
    );
    final double widthInDegrees = eastLongitude - westLongitude;
    final double heightInDegrees = northLatitude - southLatitude;
    final int gridWidth = validateDimension(
      "Width",
      widthInDegrees,
      resolutionInDegrees
    );
    final int gridHeight = validateDimension(
      "Height",
      heightInDegrees,
      resolutionInDegrees
    );
    return ModelGrid.create(
      gridWidth,
      gridHeight,
      new Envelope(westLongitude, eastLongitude, southLatitude, northLatitude)
    );
  }

  private int validateDimension(
    final String dimensionName,
    final double dimensionSize,
    final double resolution
  ) {
    final double gridDimension = dimensionSize / resolution;
    checkState(
      isMathematicalInteger(gridDimension),
      String.format(
        "%s must be an exact multiple of the resolution. " +
          "%s: %s degrees, Resolution: %s degrees.",
        dimensionName,
        dimensionName,
        dimensionSize,
        resolution
      )
    );
    return (int) gridDimension;
  }
}
