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

import static com.google.common.base.Preconditions.checkArgument;
import static java.lang.Double.isNaN;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.allocators.Allocator;

/**
 * A {@link DerivedLevelFactory} base for building an immutable
 * {@link DoubleGrid} from a resolved {@link Allocator}: applies the allocator
 * to every cell and hands the resulting per-cell values to
 * {@link #postProcess} before building the grid via {@link #makeGrid}.
 * Subclasses fix the concrete {@link DoubleGrid} type and whether to normalise
 * the values (see {@link AbstractNormalisedDoubleGridFromAllocatorFactory}).
 * Mutable grids are the run's, so their factories don't extend this one and
 * share only the calculation of the values.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
abstract class AbstractDoubleGridFromAllocatorFactory<
  S extends Scope,
  G extends DoubleGrid
> extends DerivedLevelFactory<S, G> {

  private final Factory<? super S, ? extends ModelGrid> modelGrid;
  private final Factory<? super S, ? extends Allocator> allocator;

  /**
   * @param modelGrid the grid whose cells to give a value
   * @param allocator gives each cell's value; {@link Double#NaN} excludes the
   *                  cell
   * @return the per-cell values, indexed {@code [x][y]}
   * @throws IllegalArgumentException if the allocator returns a negative,
   *                                  non-NaN value
   */
  static double[][] valuesFromAllocator(
    final ModelGrid modelGrid,
    final Allocator allocator
  ) {
    final double[][] values = modelGrid.makeDoubleArray();
    modelGrid.getAllCells().forEach(cell -> {
      final double value = allocator.applyAsDouble(cell);
      checkArgument(
        isNaN(value) || value >= 0,
        "Allocator returned negative value at %s",
        cell
      );
      values[cell.getX()][cell.getY()] = value;
    });
    return values;
  }

  /**
   * @throws IllegalArgumentException if the allocator returns a negative,
   *                                  non-NaN value
   */
  @Override
  protected G newInstance(final S scope) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Allocator allocator = resolve(this.allocator, scope).get();
    final double[][] values = valuesFromAllocator(modelGrid, allocator);
    return makeGrid(modelGrid, postProcess(scope, modelGrid, values));
  }

  /**
   * @param scope     the scope being resolved against
   * @param modelGrid the resolved grid to build over
   * @param values    the raw per-cell allocator values, indexed {@code [x][y]}
   * @return the values to actually build the grid from; the base implementation
   *         returns {@code values} unchanged
   */
  protected double[][] postProcess(
    final S scope,
    final ModelGrid modelGrid,
    final double[][] values
  ) {
    return values;
  }

  /**
   * @param modelGrid the resolved grid to build over
   * @param values    the final per-cell values, indexed {@code [x][y]}
   * @return the built grid
   */
  abstract G makeGrid(final ModelGrid modelGrid, final double[][] values);
}
