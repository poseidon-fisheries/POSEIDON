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

package uk.ac.ox.poseidon.biology.biomass;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} for a {@link CommonBiomassGrower}. Built via
 * {@link Factories#commonBiomassGrower}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class CommonBiomassGrowerFactory
  extends SimulationLevelFactory<CommonBiomassGrower>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends BiomassGrid
  > biomassGrid;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends CarryingCapacityGrid
  > carryingCapacityGrid;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends BiomassGrowthRule
  > biomassGrowthRule;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends BiomassRecruitmentAllocator
  > biomassRecruitmentAllocator;

  @Override
  protected CommonBiomassGrower newInstance(final SimulationScope<Void> scope) {
    return new CommonBiomassGrower(
      resolve(biomassGrid, scope).get(),
      resolve(carryingCapacityGrid, scope).get(),
      resolve(biomassGrowthRule, scope).get(),
      resolve(biomassRecruitmentAllocator, scope).get()
    );
  }
}
