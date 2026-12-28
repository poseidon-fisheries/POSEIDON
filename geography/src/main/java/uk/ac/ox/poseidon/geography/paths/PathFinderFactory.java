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

package uk.ac.ox.poseidon.geography.paths;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * A {@link SimulationLevelFactory} for this package's default
 * {@link GridPathFinder}: a {@link BresenhamPathFinder} heuristic falling back
 * to an {@link AStarPathFinder} (via {@link FallbackGridPathfinder}), wrapped
 * in a {@link CachingGridPathFinder} backed by the resolved {@link PathCache}
 * and {@link AccessibleWaterCellsCache}. One per simulation because the A*
 * search keeps state between calls and is not safe to share between simulations
 * running in parallel; the two caches can be, and are when their inputs are.
 * Built via
 * {@link Factories#pathFinder(uk.ac.ox.poseidon.core.Factory, uk.ac.ox.poseidon.core.Factory, uk.ac.ox.poseidon.core.Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PathFinderFactory extends SimulationLevelFactory<GridPathFinder> {

  private final Factory<
    ? super SimulationScope<?>,
    ? extends BathymetricGrid
  > bathymetricGrid;
  private final Factory<? super SimulationScope<?>, ? extends Ports> ports;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends DistanceCalculator
  > distance;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends PathCache<Cell>
  > pathCache;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends AccessibleWaterCellsCache
  > accessibleWaterCellsCache;

  @Override
  protected GridPathFinder newInstance(final SimulationScope<Void> scope) {
    final BathymetricGrid bathymetricGrid = resolve(
      this.bathymetricGrid,
      scope
    ).get();
    final var portCells = resolve(ports, scope)
      .get()
      .stream()
      .map(port -> bathymetricGrid.getModelGrid().toCell(port.getPoint()))
      .collect(toImmutableSet());
    return new CachingGridPathFinder(
      new FallbackGridPathfinder(
        new BresenhamPathFinder(bathymetricGrid, portCells),
        new AStarPathFinder(
          bathymetricGrid,
          portCells,
          resolve(distance, scope).get()
        )
      ),
      resolve(pathCache, scope).get(),
      resolve(accessibleWaterCellsCache, scope).get()
    );
  }
}
