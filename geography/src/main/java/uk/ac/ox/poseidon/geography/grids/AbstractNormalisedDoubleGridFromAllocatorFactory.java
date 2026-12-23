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

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.allocators.Allocator;

/**
 * An {@link AbstractDoubleGridFromAllocatorFactory} that rescales every cell's
 * raw allocator value so the grid's total equals a fixed {@code totalValue},
 * preserving each cell's relative share.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
abstract class AbstractNormalisedDoubleGridFromAllocatorFactory<
  S extends Scope,
  G extends DoubleGrid
> extends AbstractDoubleGridFromAllocatorFactory<S, G> {

  private final Factory<? super S, ? extends Number> totalValue;

  /**
   * @param modelGrid  factory for the grid to build over
   * @param allocator  factory for the allocator assigning each cell's raw value
   * @param totalValue factory for the value the grid's values should sum to
   *                   once normalised
   */
  protected AbstractNormalisedDoubleGridFromAllocatorFactory(
    final Factory<? super S, ? extends ModelGrid> modelGrid,
    final Factory<? super S, ? extends Allocator> allocator,
    final Factory<? super S, ? extends Number> totalValue
  ) {
    super(modelGrid, allocator);
    this.totalValue = totalValue;
  }

  /**
   * @param modelGrid  the grid the values are for
   * @param values     the raw per-cell values, indexed {@code [x][y]}; rescaled
   *                   in place
   * @param totalValue what the values should sum to, leaving out the excluded
   *                   ({@code NaN}) cells
   * @return {@code values}, rescaled
   * @throws IllegalArgumentException if the total value or the sum of the
   *                                  values isn't positive
   */
  static double[][] rescaleToTotal(
    final ModelGrid modelGrid,
    final double[][] values,
    final double totalValue
  ) {
    // Added up plainly, in cell order: DoubleStream.sum() may round differently
    final double sum = modelGrid
      .getAllCells()
      .mapToDouble(cell -> values[cell.getX()][cell.getY()])
      .filter(value -> !isNaN(value))
      .reduce(0, Double::sum);
    checkArgument(totalValue > 0, "Total value must be positive");
    checkArgument(sum > 0, "Sum of values must be positive");
    final double scale = totalValue / sum;
    for (int x = 0; x < values.length; x++) {
      for (int y = 0; y < values[x].length; y++) {
        if (!isNaN(values[x][y])) {
          values[x][y] *= scale;
        }
      }
    }
    return values;
  }

  /**
   * @throws IllegalArgumentException if the resolved total value or the sum of
   *                                  the values isn't positive
   */
  @Override
  protected double[][] postProcess(
    final S scope,
    final ModelGrid modelGrid,
    final double[][] values
  ) {
    return rescaleToTotal(
      modelGrid,
      values,
      resolve(totalValue, scope).get().doubleValue()
    );
  }
}
