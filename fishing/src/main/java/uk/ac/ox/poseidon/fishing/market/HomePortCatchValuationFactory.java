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

package uk.ac.ox.poseidon.fishing.market;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.homePort;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of {@link HomePortCatchValuation},
 * built via {@link Factories#homePortCatchValuation}. Its valuation reads the
 * home port of the vessel it is built for, and keeps that vessel's cache.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class HomePortCatchValuationFactory
  extends AgentLevelFactory<Vessel, HomePortCatchValuation>
{

  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends CatchCategoriser
  > catchCategoriser;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends MarketGrid
  > marketGrid;

  @Override
  protected HomePortCatchValuation newInstance(final AgentScope<Vessel> scope) {
    return new HomePortCatchValuation(
      toSupplier(contextualised(scope, homePort())),
      resolve(catchCategoriser, scope).get(),
      resolve(clock(), scope).get(),
      resolve(marketGrid, scope).get()
    );
  }
}
