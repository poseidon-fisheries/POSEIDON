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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.biology.biomass.CarryingCapacityGrid;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} counterpart of
 * {@link ProportionOfCarryingCapacityAllocator}, built via
 * {@link Factories#proportionOfCarryingCapacityAllocator(Factory, ReporterFactory)}/
 * {@link Factories#fullCarryingCapacityAllocator(Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ProportionOfCarryingCapacityAllocatorFactory
  extends SimulationLevelFactory<ProportionOfCarryingCapacityAllocator>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends CarryingCapacityGrid
  > carryingCapacityGrid;
  private final ReporterFactory<
    ? super Void,
    ? super Void,
    Double
  > proportionSupplier;

  @Override
  protected ProportionOfCarryingCapacityAllocator newInstance(
    final SimulationScope<Void> scope
  ) {
    return new ProportionOfCarryingCapacityAllocator(
      resolve(carryingCapacityGrid, scope).get(),
      toSupplier(contextualised(scope, proportionSupplier))
    );
  }
}
