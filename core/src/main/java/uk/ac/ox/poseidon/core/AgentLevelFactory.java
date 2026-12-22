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

import java.util.function.Function;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A {@link Factory} building one component per {@link Agent}, kept in the
 * agent's {@link Components}: shared by every resolution for that agent, never
 * by two agents, and taken back when the agent exits. Its build receives the
 * agent's {@link AgentScope}, contextualises reporters with the agent, and
 * registers for it.
 * <p>
 * A component's history starts when it is built: at the agent's creation, for
 * what the agent is made of from the start, or at the first resolution or
 * selection, for what only a selector's entry uses. A component that listens
 * knows only what has happened since then. Its registrations stay active for
 * the rest of the agent's lifetime, whether or not the agent is present
 * meanwhile.
 * <p>
 * Declare this level when the component's type is a kind of thing that is an
 * agent's in the world being modelled: it would go with the agent if the agent
 * left for good, as a vessel's gear, engine or memory would. That holds even
 * when the component is stateless or identical for every agent: two vessels
 * with the same model of engine have two engines. A component that holds
 * mutable state for an agent, or whose build registers for it, is the agent's
 * too. A value or calculation that is nobody's is a
 * {@link DerivedLevelFactory}, per agent when an input is, or, when it
 * contextualises, a {@link ContextLevelFactory}.
 * <p>
 * It accepts the scope of any agent of type {@code A} or narrower, and its
 * build receives that scope as an {@code AgentScope<A>}: a factory generic in
 * its agent, typed on {@code Object}, builds for vessels. {@link AgentScope}
 * says why that is sound.
 *
 * @param <A> the type of the agents it builds for
 * @param <C> the type of the component
 */
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
public abstract class AgentLevelFactory<
  A,
  C
> extends ComponentFactory<AgentScope<? extends A>, AgentScope<A>, C> {

  /**
   * @param scope the agent's build scope
   * @param input the reporter to resolve and contextualise
   * @param <A>   the type of the agent
   * @param <T>   the type of the reporter's input
   * @param <R>   the type of the reporter's result
   * @return a function that applies the reporter with the agent as context
   */
  protected static <A, T, R> Function<T, R> contextualised(
    final AgentScope<A> scope,
    final ReporterFactory<
      ? super AgentScope<A>,
      ? super A,
      ? super T,
      ? extends R
    > input
  ) {
    return SimulationScope.contextualised(scope, input);
  }

  /**
   * Registers a listener on the agent's event manager, so that it receives
   * the events the agent broadcasts, until the agent exits.
   *
   * @param scope    the agent's build scope
   * @param listener the listener to register
   */
  protected static void addListener(
    final AgentScope<?> scope,
    final Listener<?> listener
  ) {
    scope.addListener(listener);
  }

  /**
   * Registers the agent's listener on the simulation's event manager, so that
   * it receives the events broadcast across the simulation, until the agent exits,
   * whether or not the agent is present meanwhile.
   *
   * @param scope    the agent's build scope
   * @param listener the listener to register
   */
  protected static void addSimulationListener(
    final AgentScope<?> scope,
    final Listener<?> listener
  ) {
    final EventManager eventManager = scope.getSimulation().getEventManager();
    eventManager.addListener(listener);
    scope
      .getFactoryComponents()
      .addTeardown(() -> eventManager.removeListener(listener));
  }

  @Override
  protected Class<? extends Scope> scopeClass() {
    return AgentScope.class;
  }
}
