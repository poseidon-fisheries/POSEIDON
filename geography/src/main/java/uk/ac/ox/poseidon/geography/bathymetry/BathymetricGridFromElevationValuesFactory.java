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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link DerivedLevelFactory} for a {@link DefaultBathymetricGrid} built
 * directly from one literal elevation value per cell (no aggregation, unlike
 * {@link BathymetricGridFactory}'s subclasses): {@code elevationValues} must
 * have exactly one entry per grid cell, in row-major (x-then-y) order. Built
 * via
 * {@link Factories#bathymetricGridFromElevationValues(Factory, java.util.List)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class BathymetricGridFromElevationValuesFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  BathymetricGrid
> {

  private final Factory<? super S, ? extends ModelGrid> modelGrid;

  @Singular
  private final ImmutableList<Double> elevationValues;

  @Override
  protected BathymetricGrid newInstance(final S scope) {
    final ModelGrid modelGrid = resolve(
      checkNotNull(this.modelGrid),
      scope
    ).get();
    final List<Double> elevationValues = checkNotNull(this.elevationValues);
    final int height = modelGrid.getGridHeight();
    final int width = modelGrid.getGridWidth();
    final int expectedCells = height * width;
    checkArgument(
      elevationValues.size() == expectedCells,
      "The model grid has %s cells but only %s elevation values were provided.",
      expectedCells,
      elevationValues.size()
    );
    final double[][] elevationGrid = new double[width][height];
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        elevationGrid[x][y] = elevationValues.get(x + y * width);
      }
    }
    return new DefaultBathymetricGrid(modelGrid, elevationGrid);
  }
}
