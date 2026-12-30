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

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;

/**
 * A factory building one component per agent receives the agent's scope, and
 * what its build registers for the agent lasts until the agent's components end.
 */
class AgentLevelFactoryTest {

  // Kept in fields: a scope holds its simulation and agent weakly
  private final Simulation simulation = Scenario.builder()
    .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
    .build()
    .startNewSimulation();
  private final TestAgent agent = new TestAgent(Map.of("gear", "PS"));
  private final AgentScope<TestAgent> scope = AgentScope.of(
    SimulationScope.of(simulation),
    agent
  );
  private final List<String> heardEvents = new ArrayList<>();

  @AfterEach
  void finish() {
    simulation.finish();
  }

  @Test
  void aBuildReceivesTheAgentsScopeAndReadsItsAttributes() {
    assertThat(resolve(new AttributesFactory(), scope).get()).containsEntry(
      "gear",
      "PS"
    );
  }

  @Test
  void aListenerOnTheAgentHearsItsEventsUntilTheAgentsStoreEnds() {
    resolve(new AgentListenerFactory(), scope).get();
    agent.getEventManager().broadcast("before");
    simulation.getEventManager().broadcast("elsewhere");
    agent.getFactoryComponents().end();
    agent.getEventManager().broadcast("after");

    assertThat(heardEvents).containsExactly("before");
  }

  @Test
  void aListenerOnTheSimulationHearsItsEventsUntilTheAgentsStoreEnds() {
    resolve(new SimulationListenerFactory(), scope).get();
    simulation.getEventManager().broadcast("before");
    agent.getEventManager().broadcast("elsewhere");
    agent.getFactoryComponents().end();
    simulation.getEventManager().broadcast("after");

    assertThat(heardEvents).containsExactly("before");
  }

  @Getter
  @RequiredArgsConstructor
  private static final class TestAgent implements Agent {

    private final EventManager eventManager = new SimpleEventManager();
    private final Components factoryComponents = new Components();
    private final Map<String, Object> attributes;
    private final String label = "test agent";
  }

  /** Gives the attributes its build reads from the agent's scope. */
  private static final class AttributesFactory
    extends AgentLevelFactory<Object, Map<String, Object>>
  {

    @Override
    protected Map<String, Object> newInstance(final AgentScope<Object> scope) {
      return scope.getAttributes();
    }
  }

  /** Registers a listener on the agent's event manager. */
  private final class AgentListenerFactory
    extends AgentLevelFactory<Object, Object>
  {

    @Override
    protected Object newInstance(final AgentScope<Object> scope) {
      addListener(scope, new SimpleListener<>(String.class, heardEvents::add));
      return new Object();
    }
  }

  /** Registers the agent's listener on the simulation's event manager. */
  private final class SimulationListenerFactory
    extends AgentLevelFactory<Object, Object>
  {

    @Override
    protected Object newInstance(final AgentScope<Object> scope) {
      addSimulationListener(
        scope,
        new SimpleListener<>(String.class, heardEvents::add)
      );
      return new Object();
    }
  }
}
