/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

package uk.ac.ox.poseidon.core;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.function.Function;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import sim.engine.Steppable;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A {@link Factory} whose produced object is kept in its {@link Simulation}'s
 * {@link Components} — one instance per simulation run, shared by every resolution within
 * that run, but never shared across different runs.
 * <p>
 * Declare this level when the product's type is a kind of thing that is the
 * run's: it is no agent's and would start afresh in a new run, such as a market
 * whose prices move, or the records of what happened. A product that holds
 * mutable state for the run, or whose build registers with the simulation or
 * changes what its inputs give it, is the run's too. A value or calculation that is nobody's and only uses
 * the simulation's services (its random number generator, its clock, its event
 * manager) takes them as inputs of a {@link DerivedLevelFactory}, which is then
 * simulation-level anyway.
 */
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
public abstract class SimulationLevelFactory<P> extends ComponentFactory<
  SimulationScope,
  SimulationScope,
  P
> {

  /**
   * @param scope           the simulation's build scope
   * @param reporterFactory the reporter to resolve and contextualise
   * @return a function that applies the reporter with the void context
   */
  protected static <T, R> Function<T, R> contextualised(
    final SimulationScope scope,
    final ReporterFactory<? super Void, ? super T, ? extends R> reporterFactory
  ) {
    final var reporter = resolve(reporterFactory, scope).get();
    return argument -> reporter.apply(null, argument);
  }

  /**
   * Registers a listener on the simulation's event manager, so that it
   * receives the events broadcast across the simulation from now on.
   *
   * @param scope    the simulation's build scope
   * @param listener the listener to register
   */
  protected static void addListener(
    final SimulationScope scope,
    final Listener<?> listener
  ) {
    scope.getSimulation().getEventManager().addListener(listener);
  }

  /**
   * Registers a process to run once, when the simulation finishes.
   *
   * @param scope   the simulation's build scope
   * @param process the process to run
   */
  protected static void addFinalProcess(
    final SimulationScope scope,
    final Steppable process
  ) {
    scope.addFinalProcess(process);
  }

  @Override
  protected Class<? extends Scope> level() {
    return SimulationScope.class;
  }
}
