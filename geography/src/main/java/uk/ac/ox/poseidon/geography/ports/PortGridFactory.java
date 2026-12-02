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

package uk.ac.ox.poseidon.geography.ports;

import static java.text.MessageFormat.format;
import static java.util.Comparator.comparingDouble;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.field.grid.SparseGrid2D;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.utils.Pair;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link DerivedLevelFactory} for an {@link ImmutablePortGrid} built from a
 * fixed list of (port, coordinate) pairs: each port's coordinate is snapped to
 * a valid land cell — its own cell if suitable, otherwise the closest suitable
 * land neighbour by resolved {@link DistanceCalculator}. Built via
 * {@link Factories#portGrid(Factory, Factory, Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PortGridFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  ImmutablePortGrid
> {

  private static final System.Logger logger = System.getLogger(
    PortGridFactory.class.getName()
  );

  private final Factory<
    ? super S,
    ? extends List<Pair<Port, Coordinate>>
  > ports;
  private final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid;
  private final Factory<
    ? super S,
    ? extends DistanceCalculator
  > distanceCalculator;

  @Override
  protected ImmutablePortGrid newInstance(final S scope) {
    final BathymetricGrid bathymetricGrid = resolve(
      this.bathymetricGrid,
      scope
    ).get();
    final DistanceCalculator distanceCalculator = resolve(
      this.distanceCalculator,
      scope
    ).get();
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final SparseGrid2D sparseGrid2D = new SparseGrid2D(
      modelGrid.getGridWidth(),
      modelGrid.getGridHeight()
    );
    resolve(ports, scope)
      .get()
      .forEach(pair -> {
        final Port port = pair.getFirst();
        final Coordinate coordinate = pair.getSecond();
        final Cell cell = coordinateToCell(
          bathymetricGrid,
          coordinate,
          distanceCalculator
        ).orElseThrow(() ->
          new RuntimeException(
            format(
              "No suitable land cell found for port {0} near {1}",
              port,
              coordinate
            )
          )
        );
        sparseGrid2D.setObjectLocation(port, cell.getX(), cell.getY());
      });
    return new ImmutablePortGrid(sparseGrid2D, bathymetricGrid);
  }

  private Optional<Cell> coordinateToCell(
    final BathymetricGrid bathymetricGrid,
    final Coordinate coordinate,
    final DistanceCalculator distanceCalculator
  ) {
    final ModelGrid modelGrid = bathymetricGrid.getModelGrid();
    final Cell cell = modelGrid.toCell(coordinate);
    return isValidPortCell(bathymetricGrid, cell)
      ? Optional.of(cell)
      : bathymetricGrid
          .getLandNeighbours(cell)
          .filter(landNeighbour ->
            isValidPortCell(bathymetricGrid, landNeighbour)
          )
          .min(
            comparingDouble(landNeighbour ->
              distanceCalculator.distanceInKm(
                coordinate,
                modelGrid.toCoordinate(landNeighbour)
              )
            )
          );
  }

  private boolean isValidPortCell(
    final BathymetricGrid bathymetricGrid,
    final Cell cell
  ) {
    return (
      bathymetricGrid.getModelGrid().isInGrid(cell) &&
      bathymetricGrid.isLand(cell) &&
      bathymetricGrid.getWaterNeighbours(cell).findAny().isPresent()
    );
  }
}
