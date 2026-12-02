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

package uk.ac.ox.poseidon.fishing.vessels;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import uk.ac.ox.poseidon.core.ContextLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Gives a test build the vessel its scope is for, which no scope hands out,
 * by contextualising a reporter of its context.
 */
final class ContextVesselFactory extends ContextLevelFactory<Vessel, Vessel> {

  /**
   * @param scope a vessel's scope, or a narrower one
   * @return the vessel {@code scope} is for
   */
  static Vessel vesselOf(final SimulationScope<Vessel> scope) {
    return resolve(new ContextVesselFactory(), scope).get();
  }

  @Override
  protected Vessel newInstance(final SimulationScope<Vessel> scope) {
    final Reporter<Vessel, Object, Vessel> context = (vessel, _) -> vessel;
    return contextualised(scope, globalReporter(context)).apply(null);
  }
}
