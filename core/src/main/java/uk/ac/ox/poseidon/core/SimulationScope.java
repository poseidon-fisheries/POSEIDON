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

package uk.ac.ox.poseidon.core;

import java.lang.ref.WeakReference;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import sim.engine.Steppable;

/**
 * A {@link Scope} tied to a single {@link Simulation} run, used by factories
 * whose output must not be shared across simulations (see
 * {@code SimulationLevelFactory}). It does not offer the simulation itself.
 * Holds the simulation via a {@link WeakReference} so a scope kept alive
 * elsewhere doesn't itself keep a finished simulation from being
 * garbage-collected. In tests, keep the simulation in a field: one that only
 * the scope references, such as a local variable not used afterwards, can be
 * collected mid-test, and the test then fails at random.
 */
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class SimulationScope extends Scope {

  @EqualsAndHashCode.Include
  @ToString.Include
  private final WeakReference<Simulation> simulation;

  private SimulationScope(final WeakReference<Simulation> simulation) {
    this.simulation = simulation;
  }

  /**
   * @param simulation the simulation whose scope is created
   * @return a scope over the simulation
   */
  public static SimulationScope of(final Simulation simulation) {
    return new SimulationScope(new WeakReference<>(simulation));
  }

  /**
   * @param scope the scope whose simulation reference this scope shares
   */
  protected SimulationScope(final SimulationScope scope) {
    this(scope.simulation);
  }

  /**
   * Package-private: a build never reads the simulation. It takes the
   * simulation's services (its random number generator, clock, event manager
   * and run id) as inputs, whose factories, in this package, are the only
   * builds that read it.
   *
   * @return the scoped simulation, or {@code null} if it has already been
   *         garbage-collected.
   */
  Simulation getSimulation() {
    return simulation.get();
  }

  /** @return the components of this scope's owner */
  Components getFactoryComponents() {
    return getSimulation().getFactoryComponents();
  }

  @Override
  protected Scope at(final Class<? extends Scope> level) {
    return level == SimulationScope.class
      ? new SimulationScope(this)
      : super.at(level);
  }

  /**
   * Registers a process to run once, when the simulation finishes.
   * Package-private: only a {@link SimulationLevelFactory} registers one,
   * through its protected static, since an end-of-run process belongs to the
   * simulation.
   *
   * @param process the process to run
   */
  void addFinalProcess(final Steppable process) {
    getSimulation().addFinalProcess(process);
  }
}
