/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.fishing.vessels.holds;

import static lombok.AccessLevel.PACKAGE;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import javax.measure.Quantity;
import javax.measure.quantity.Mass;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * A {@link AgentLevelFactory} counterpart of
 * {@link StandardBiomassHold}, which refuses to be ended while
 * it holds catch, built via {@link Factories#standardBiomassHold}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class StandardBiomassHoldFactory
  extends AgentLevelFactory<Vessel, StandardBiomassHold>
{

  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Quantity<Mass>
  > capacity;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends CatchCategoriser
  > catchCategoriser;

  @Override
  protected StandardBiomassHold newInstance(final AgentScope<Vessel> scope) {
    final StandardBiomassHold hold = new StandardBiomassHold(
      resolve(catchCategoriser, scope),
      resolve(capacity, scope).get().to(KILOGRAM).getValue().doubleValue()
    );
    BiomassHold.refuseToEndWithCatch(scope, hold);
    return hold;
  }
}
