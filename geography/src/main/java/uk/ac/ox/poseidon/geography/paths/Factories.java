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

package uk.ac.ox.poseidon.geography.paths;

import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * Factories for finding and measuring paths over a
 * {@link uk.ac.ox.poseidon.geography.grids.ModelGrid}: path finders, the
 * caches they consult, and what measures the paths they find.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param bathymetricGrid factory for the grid to find water/land cells on
   * @param ports        factory for the model's ports
   * @param distance        factory for the distance calculator
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link DefaultPathCache}
   * @see PathCacheFactory
   */
  public static <S extends Scope> PathCacheFactory<S> pathCache(
    final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid,
    final Factory<? super S, ? extends Ports> ports,
    final Factory<? super S, ? extends DistanceCalculator> distance
  ) {
    return new PathCacheFactory<>(bathymetricGrid, ports, distance);
  }

  /**
   * @param bathymetricGrid factory for the grid to find water/land cells on
   * @param ports        factory for the model's ports
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link AccessibleWaterCellsCache}
   * @see AccessibleWaterCellsCacheFactory
   */
  public static <S extends Scope> AccessibleWaterCellsCacheFactory<S> accessibleWaterCellsCache(
    final Factory<? super S, ? extends BathymetricGrid> bathymetricGrid,
    final Factory<? super S, ? extends Ports> ports
  ) {
    return new AccessibleWaterCellsCacheFactory<>(bathymetricGrid, ports);
  }

  /**
   * @param bathymetricGrid factory for the grid to find water/land cells on
   * @param ports        factory for the model's ports
   * @param distance        factory for the distance calculator
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for this
   *         package's default {@link GridPathFinder}
   * @see PathFinderFactory
   */
  public static PathFinderFactory pathFinder(
    final Factory<
      ? super SimulationScope<?>,
      ? extends BathymetricGrid
    > bathymetricGrid,
    final Factory<? super SimulationScope<?>, ? extends Ports> ports,
    final Factory<
      ? super SimulationScope<?>,
      ? extends DistanceCalculator
    > distance
  ) {
    return new PathFinderFactory(
      bathymetricGrid,
      ports,
      distance,
      pathCache(bathymetricGrid, ports, distance),
      accessibleWaterCellsCache(bathymetricGrid, ports)
    );
  }

  /**
   * @param pathFinder finds the path between two cells
   * @param distance   measures the paths
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link PathLengthCalculator}
   * @see PathLengthCalculator
   */
  public static PathLengthCalculatorFactory pathLengthCalculator(
    final Factory<
      ? super SimulationScope<?>,
      ? extends GridPathFinder
    > pathFinder,
    final Factory<
      ? super SimulationScope<?>,
      ? extends DistanceCalculator
    > distance
  ) {
    return new PathLengthCalculatorFactory(pathFinder, distance);
  }
}
