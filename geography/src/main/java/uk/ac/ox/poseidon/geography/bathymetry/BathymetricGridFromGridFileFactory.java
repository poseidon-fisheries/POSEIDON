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

package uk.ac.ox.poseidon.geography.bathymetry;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import java.awt.geom.Point2D;
import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.geotools.api.referencing.operation.MathTransform2D;
import org.geotools.api.referencing.operation.TransformException;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.aggregators.Aggregator;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.CoverageWrapper;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link BathymetricGridFactory} whose elevation samples come from a raster
 * grid file (e.g. GeoTIFF, via GeoTools' {@link CoverageWrapper}), reprojected
 * cell-by-cell into this codebase's {@link ModelGrid}. Built via
 * {@link Factories#bathymetricGridFromGridFile(Factory, Factory, Factory, boolean)}.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class BathymetricGridFromGridFileFactory<S extends Scope> extends BathymetricGridFactory<S> {

  private final Factory<? super S, ? extends Path> path;

  /**
   * @param path       factory for the raster grid file to read
   * @param modelGrid  factory for the grid this bathymetry is defined over
   * @param aggregator factory for the aggregator combining a cell's samples
   * @param inverted   whether to negate every sample value
   */
  public BathymetricGridFromGridFileFactory(
    final Factory<? super S, ? extends Path> path,
    final Factory<? super S, ? extends ModelGrid> modelGrid,
    final Factory<? super S, ? extends Aggregator> aggregator,
    final boolean inverted
  ) {
    super(modelGrid, aggregator, inverted);
    this.path = path;
  }

  @Override
  protected Map<Cell, Collection<Double>> readElevationValues(
    final ModelGrid modelGrid,
    final S scope
  ) {
    final File gridFile = resolve(path, scope).get().toFile();
    final CoverageWrapper coverageWrapper = new CoverageWrapper(gridFile);
    final Multimap<Cell, Double> elevationValues = ArrayListMultimap.create();
    final MathTransform2D gridToCRS2D = coverageWrapper
      .getCoverage()
      .getGridGeometry()
      .getGridToCRS2D();

    // worldPos will be mutated while reading
    final Point2D.Double worldPos = new Point2D.Double();
    coverageWrapper.processGrid((x, y, value) -> {
      try {
        gridToCRS2D.transform(new Point2D.Double(x, y), worldPos);
        final Cell cell = modelGrid.toCell(Coordinate.fromPoint2D(worldPos));
        final double elevation = isInverted() ? -value : value;
        elevationValues.put(cell, elevation);
      } catch (final TransformException e) {
        throw new RuntimeException(e);
      }
    });
    return elevationValues.asMap();
  }
}
