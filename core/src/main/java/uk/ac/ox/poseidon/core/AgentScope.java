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

package uk.ac.ox.poseidon.core;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A {@link SimulationScope} narrowed to one {@link Agent}, for factories
 * building one component per agent ({@link AgentLevelFactory}). Builds in it
 * resolve their inputs to the agent's {@link Components} and contextualise reporters with
 * the agent. A build reads the agent's attributes, and registers for the
 * agent, through this scope, which gives each registration's teardown to the
 * agent's {@link Components}, so that it is taken back when they end.
 * <p>
 * No scope hands out its agent, and nothing on this class is typed by its
 * agent type {@code A} except in argument positions. That is what makes it
 * sound for a factory generic in its agent to build in a vessel's scope: an
 * {@code AgentLevelFactory<A, C>} accepts any {@code AgentScope<? extends A>},
 * and its build receives it as an {@code AgentScope<A>}, so a factory typed on
 * {@code Object} receives a vessel's scope as an {@code AgentScope<Object>}.
 * A member that returned the agent, or anything typed by {@code A}, would let
 * that build receive a vessel as something it is not.
 * <p>
 * The type parameter has no bound, so that such a factory can name any agent
 * type, but only an agent has a scope: {@link #of} requires one. Holds the
 * agent via a {@link WeakReference}, so that scoping to an agent never itself
 * keeps it alive past its natural lifetime. In tests, keep the agent in a
 * field, for the reason given in {@link SimulationScope}.
 *
 * @param <A> the type of the agent, which is the context of the components
 *            built in this scope
 */
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
public final class AgentScope<A> extends SimulationScope {

  // Typed as A for the teardowns and registries that take it; of() requires
  // it to be an Agent, which supplies the event manager, components and attributes.
  @ToString.Include
  @EqualsAndHashCode.Include
  private final WeakReference<A> agent;

  private AgentScope(
    final SimulationScope simulationScope,
    final WeakReference<A> agent
  ) {
    super(simulationScope);
    this.agent = agent;
  }

  /**
   * @param simulationScope the simulation scope to narrow
   * @param agent           the agent to scope to
   * @param <A>             the type of the agent
   * @return the scope of {@code agent}, in the simulation of
   *         {@code simulationScope}
   */
  public static <A extends Agent> AgentScope<A> of(
    final SimulationScope simulationScope,
    final A agent
  ) {
    return new AgentScope<>(simulationScope, new WeakReference<>(agent));
  }

  <T, R> Function<T, R> contextualised(
    final ReporterFactory<? super A, ? super T, ? extends R> reporterFactory
  ) {
    final var reporter = resolve(reporterFactory, this).get();
    return argument -> reporter.apply(agent.get(), argument);
  }

  private Agent getAgent() {
    return (Agent) agent.get();
  }

  /** @return the {@link Agent#getLabel() label} of this scope's agent */
  public String getAgentLabel() {
    return getAgent().getLabel();
  }

  /** Reselects the agent's components after an attribute update. */
  public void reselectComponents() {
    getFactoryComponents().reselect();
  }

  /** @return the agent's current attributes */
  public Map<String, Object> getAttributes() {
    return getAgent().getAttributes();
  }

  /** @return the scoped agent's components */
  @Override
  Components getFactoryComponents() {
    return getAgent().getFactoryComponents();
  }

  /**
   * Registers a listener on the agent's event manager, so that it receives
   * the events the agent broadcasts from now on, until the agent's
   * components end.
   *
   * @param listener the listener to register
   */
  void addListener(final Listener<?> listener) {
    final EventManager eventManager = getAgent().getEventManager();
    eventManager.addListener(listener);
    getFactoryComponents().addTeardown(() ->
      eventManager.removeListener(listener)
    );
  }

  /**
   * Runs {@code teardown} with the agent when the agent's components end, as their
   * own teardowns run, the last added first. A teardown that throws
   * refuses the end.
   *
   * @param teardown takes back, for the agent, what a build did
   */
  public void addTeardown(final Consumer<? super A> teardown) {
    final A agent = this.agent.get();
    getFactoryComponents().addTeardown(() -> teardown.accept(agent));
  }

  /**
   * Registers {@code item} for the agent in {@code registry}, until the agent's
   * components end.
   *
   * @param registry the structure to register {@code item} in
   * @param item     what to register for the agent
   * @param <T>      the type of what is registered
   */
  public <T> void register(
    final AgentRegistry<? super A, ? super T> registry,
    final T item
  ) {
    getFactoryComponents().addTeardown(registry.register(agent.get(), item));
  }
}
