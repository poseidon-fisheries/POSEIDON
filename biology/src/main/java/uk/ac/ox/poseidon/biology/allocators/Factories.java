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

package uk.ac.ox.poseidon.biology.allocators;

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import uk.ac.ox.poseidon.biology.biomass.CarryingCapacityGrid;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.ValueFactory;

/**
 * Factories for {@link uk.ac.ox.poseidon.geography.allocators.Allocator}s over
 * biomass grids.
 */
@SuppressWarnings("overloads")
public final class Factories {

  private Factories() {}

  /**
   * @param carryingCapacityGrid factory for the grid to weigh cells by
   * @param proportion           the proportion (in {@code [0, 1]}) to weigh
   *                             each cell by, asked with no context
   * @return a {@link uk.ac.ox.poseidon.core.RelativeScopeFactory} for a
   *         {@link ProportionOfCarryingCapacityAllocator}
   * @see ProportionOfCarryingCapacityAllocator
   */
  public static <S extends Scope> ProportionOfCarryingCapacityAllocatorFactory<S> proportionOfCarryingCapacityAllocator(
    final Factory<
      ? super S,
      ? extends CarryingCapacityGrid
    > carryingCapacityGrid,
    final ReporterFactory<
      ? super S,
      ? super Void,
      ? super Void,
      Double
    > proportion
  ) {
    return new ProportionOfCarryingCapacityAllocatorFactory<>(
      carryingCapacityGrid,
      proportion
    );
  }

  /**
   * @param carryingCapacityGrid the grid whose carrying capacities are
   *                             allocated a proportion of
   * @param proportion           the proportion of each cell's carrying
   *                             capacity
   * @return the same as the overload taking a {@link ValueFactory}
   *         proportion, with a constant {@code proportion}
   */
  public static <S extends Scope> ProportionOfCarryingCapacityAllocatorFactory<S> proportionOfCarryingCapacityAllocator(
    final Factory<
      ? super S,
      ? extends CarryingCapacityGrid
    > carryingCapacityGrid,
    final double proportion
  ) {
    return proportionOfCarryingCapacityAllocator(
      carryingCapacityGrid,
      constant(proportion)
    );
  }

  /**
   * @param carryingCapacityGrid factory for the grid to weigh cells by
   * @return a {@link uk.ac.ox.poseidon.core.RelativeScopeFactory} for a
   *         {@link ProportionOfCarryingCapacityAllocator} weighing every cell
   *         by its full carrying capacity
   * @see ProportionOfCarryingCapacityAllocator
   */
  public static <S extends Scope> ProportionOfCarryingCapacityAllocatorFactory<S> fullCarryingCapacityAllocator(
    final Factory<
      ? super S,
      ? extends CarryingCapacityGrid
    > carryingCapacityGrid
  ) {
    return new ProportionOfCarryingCapacityAllocatorFactory<>(
      carryingCapacityGrid,
      constant(1.0)
    );
  }
}
