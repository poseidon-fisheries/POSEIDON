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
 * A {@link SimulationLevelFactory} for a {@link MutableDoubleGrid}, with no
 * normalisation: each cell's value is exactly what the resolved
 * {@link Allocator} returned for it, but the grid can be changed afterward via
 * {@link MutableDoubleGrid#setValue} — useful for a grid whose values need to
 * be periodically re-derived from an allocator at runtime, unlike the fixed
 * {@link DoubleGridFromAllocatorFactory}. Built via
 * {@link Factories#mutableDoubleGridFromAllocator(Factory, Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MutableDoubleGridFromAllocatorFactory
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

  /**
   * @throws IllegalArgumentException if the allocator returns a negative,
   *                                  non-NaN value
   */
  @Override
  protected MutableDoubleGrid newInstance(final SimulationScope<Void> scope) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Allocator allocator = resolve(this.allocator, scope).get();
    return new MutableDoubleGrid(
      modelGrid,
      valuesFromAllocator(modelGrid, allocator)
    );
  }
}
