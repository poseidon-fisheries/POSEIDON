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

package uk.ac.ox.poseidon.geography.allocators;

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import uk.ac.ox.poseidon.core.ContextLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * Factories for {@link Allocator}s: weight functions used to place things on a
 * grid.
 */
@SuppressWarnings("overloads")
public final class Factories {

  private Factories() {}

  /**
   * @param delegateAllocator factory for the allocator to delegate to for
   *                          matching cells
   * @param cellPredicate     factory for the predicate deciding which cells are
   *                          allocated to
   * @return a {@link ContextLevelFactory} for a
   *         {@link FilteredAllocator}
   * @see FilteredAllocator
   */
  public static <X> FilteredAllocatorFactory<X> filteredAllocator(
    final Factory<
      ? super SimulationScope<X>,
      ? extends Allocator
    > delegateAllocator,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Cell,
      Boolean
    > cellPredicate
  ) {
    return new FilteredAllocatorFactory<>(delegateAllocator, cellPredicate);
  }

  /**
   * @param weightSupplier the reporter of every cell's weight, asked with no
   *                       context
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link SupplierAllocator}
   * @see SupplierAllocator
   */
  public static SupplierAllocatorFactory supplierAllocator(
    final ReporterFactory<
      ? super SimulationScope<Void>,
      ? super Void,
      ? super Void,
      Double
    > weightSupplier
  ) {
    return new SupplierAllocatorFactory(weightSupplier);
  }

  /**
   * @param weight the weight allocated to every cell
   * @return the same as {@link #supplierAllocator(ReporterFactory)}, with a
   *         constant {@code weight}
   */
  public static SupplierAllocatorFactory supplierAllocator(
    final double weight
  ) {
    return supplierAllocator(constant(weight));
  }
}
