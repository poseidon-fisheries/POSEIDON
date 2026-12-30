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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.geography.grids.AbstractDoubleGridFromAllocatorFactory.valuesFromAllocator;
import static uk.ac.ox.poseidon.geography.grids.AbstractNormalisedDoubleGridFromAllocatorFactory.rescaleToTotal;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.allocators.Allocator;

/**
 * A {@link SimulationLevelFactory} for a {@link MutableDoubleGrid} whose
 * starting values are rescaled so that they sum to a fixed {@code totalValue},
 * preserving each cell's relative share, and can be changed afterward via
 * {@link MutableDoubleGrid#setValue}. Built via
 * {@link Factories#normalisedMutableDoubleGridFromAllocator(Factory, Factory, Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class NormalisedMutableDoubleGridFromAllocatorFactory
  extends SimulationLevelFactory<MutableDoubleGrid>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends ModelGrid
  > modelGrid;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends Allocator
  > allocator;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends Number
  > totalValue;

  /**
   * @throws IllegalArgumentException if the allocator returns a negative,
   *                                  non-NaN value, or if the resolved total
   *                                  value or the sum of the values isn't
   *                                  positive
   */
  @Override
  protected MutableDoubleGrid newInstance(final SimulationScope<Void> scope) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Allocator allocator = resolve(this.allocator, scope).get();
    final double[][] values = valuesFromAllocator(modelGrid, allocator);
    return new MutableDoubleGrid(
      modelGrid,
      rescaleToTotal(
        modelGrid,
        values,
        resolve(totalValue, scope).get().doubleValue()
      )
    );
  }
}
