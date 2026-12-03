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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of
 * {@link HasStartedFishingTripToday}, which it registers on the vessel's event
 * manager. Each vessel gets one, kept for the vessel's life, so the date of its
 * last fishing trip is retained across behaviour changes, such as
 * its behaviour after a change of gear. A consumer contextualises it in its
 * vessel's scope; it cannot be built for another vessel's, so
 * {@code other(...)} refuses it. Built via
 * {@link Factories#hasStartedFishingTripToday()}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class HasStartedFishingTripTodayFactory
  extends AgentLevelFactory<Vessel, Reporter<Object, Object, Boolean>>
  implements
    ReporterFactory<AgentScope<? extends Vessel>, Object, Object, Boolean>
{

  @Override
  protected Reporter<Object, Object, Boolean> newInstance(
    final AgentScope<Vessel> scope
  ) {
    final HasStartedFishingTripToday hasStartedFishingTripToday =
      new HasStartedFishingTripToday(resolve(clock(), scope).get());
    addListener(scope, hasStartedFishingTripToday);
    return hasStartedFishingTripToday;
  }
}
