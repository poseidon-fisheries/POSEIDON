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

package uk.ac.ox.poseidon.fishing.regulations.actions;

import static lombok.AccessLevel.PACKAGE;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link DepartureNow},
 * built via {@link Factories#departureNow}.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor(access = PACKAGE)
@SuperBuilder(toBuilder = true)
public class DepartureNowFactory
  extends ReporterFactory<Vessel, Object, DepartureAction>
{

  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Gear
  > gear;

  private final Factory<? super SimulationScope<?>, ? extends Clock> clock;

  @Override
  protected Reporter<Vessel, Object, DepartureAction> newInstance(
    final Scope scope
  ) {
    return new DepartureNow(
      componentFromContext(gear),
      resolve(clock, scope).get()
    );
  }
}
