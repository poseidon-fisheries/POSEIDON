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

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.lang.ref.WeakReference;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import sim.engine.Steppable;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A {@link Scope} tied to a single {@link Simulation} run, used by factories
 * whose output must not be shared across simulations (see
 * {@code SimulationLevelFactory}). It offers a build the registrations it
 * may make, and not the simulation itself. Holds the simulation via a
 * {@link WeakReference} so a scope kept alive elsewhere doesn't itself keep a
 * finished simulation from being garbage-collected. In tests, keep the
 * simulation in a field: one that only the scope references, such as a local
 * variable not used afterwards, can be collected mid-test, and the test then
 * fails at random.
 * <p>
 * The context type is used only in argument positions: contextualising
 * supplies it to a reporter. Nothing on the scope returns its context.
 * This lets a factory that accepts a wider context build in this scope.
 *
 * @param <X> the context of components built in this scope
 */
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class SimulationScope<X> extends Scope {

  @EqualsAndHashCode.Include
  @ToString.Include
  private final WeakReference<Simulation> simulation;

  private final Supplier<? extends X> context;

  private SimulationScope(
    final WeakReference<Simulation> simulation,
    final Supplier<? extends X> context
  ) {
    this.simulation = simulation;
    this.context = context;
  }

  /**
   * @param simulation the simulation whose scope is created
   * @return a scope over the simulation, with a void context
   */
  public static SimulationScope<Void> of(final Simulation simulation) {
    return new SimulationScope<>(new WeakReference<>(simulation), () -> null);
  }

  /**
   * @param scope the scope whose simulation reference this scope shares
   * @param context supplies the context when a reporter is called
   */
  protected SimulationScope(
    final SimulationScope<?> scope,
    final Supplier<? extends X> context
  ) {
    this(scope.simulation, context);
  }

  /**
   * @param scope the scope whose simulation and context references this
   *              scope shares
   */
  protected SimulationScope(final SimulationScope<X> scope) {
    this(scope, scope.context);
  }

  // Typed on the scope's own class, so that a narrower scope resolves an input
  // that accepts only scopes of its class.
  static <S extends SimulationScope<X>, X, T, R> Function<T, R> contextualised(
    final S scope,
    final ReporterFactory<? super S, ? super X, ? super T, ? extends R> input
  ) {
    final var reporter = resolve(input, scope).get();
    // Read through the declaring class: a private field is no member of S.
    final SimulationScope<X> declaredScope = scope;
    final Supplier<? extends X> context = declaredScope.context;
    return argument -> reporter.apply(context.get(), argument);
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

  /**
   * Protected, so that the narrower scopes that carry a store of their own
   * override it; only the store routing reads it.
   *
   * @return the store of this scope's owner
   */
  protected Components getFactoryComponents() {
    return getSimulation().getFactoryComponents();
  }

  @Override
  protected Scope at(final Class<? extends Scope> level) {
    return level == SimulationScope.class
      ? new SimulationScope<Void>(this, () -> null)
      : super.at(level);
  }

  /**
   * Registers a listener on the simulation's event manager, so that it
   * receives the events the simulation's products broadcast from now on.
   *
   * @param listener the listener to register
   */
  public void addListener(final Listener<?> listener) {
    getSimulation().getEventManager().addListener(listener);
  }

  /**
   * Registers a process to run once, when the simulation finishes.
   *
   * @param process the process to run
   */
  public void addFinalProcess(final Steppable process) {
    getSimulation().addFinalProcess(process);
  }
}
