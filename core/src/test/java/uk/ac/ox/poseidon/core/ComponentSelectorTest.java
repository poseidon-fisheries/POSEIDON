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

import static java.util.Map.entry;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;

class ComponentSelectorTest {

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
    .build()
    .startNewSimulation();

  private final TestAgent agent = new TestAgent();
  private final TestAgent otherAgent = new TestAgent();
  private final AgentScope<TestAgent> scope = scopeOf(agent);
  private final AgentScope<TestAgent> otherScope = scopeOf(otherAgent);

  @AfterEach
  void finish() {
    simulation.finish();
  }

  @Test
  void aDerivedFactoryOverGlobalEntriesIsHeldPerAgent() {
    final var selector = selectedBy("gear", entry("trawl", object("trawl")));
    final var factory = new InputFactory<>(selector);

    final var component = resolve(factory, scope).get();

    assertThat(resolve(factory, scope).get()).isSameAs(component);
    assertThat(resolve(factory, otherScope).get()).isNotSameAs(component);
    assertThat(component.get()).isEqualTo("trawl");
  }

  @Test
  void nestedSelectionFollowsTheChainInEitherResolutionOrder() {
    final var trawl = object("trawl");
    final var seine = object("seine");
    final var inner = selectedBy("port", entry("A", trawl), entry("B", seine));
    final var outer = selectedBy("gear", entry("trawl", inner));
    final var outerFirst = resolve(outer, scope);
    final var innerSecond = resolve(inner, scope);
    final var innerFirst = resolve(inner, otherScope);
    final var outerSecond = resolve(outer, otherScope);

    for (final TestAgent testAgent : new TestAgent[] { agent, otherAgent }) {
      testAgent.getAttributes().put("port", "B");
    }
    scope.reselectComponents();
    otherScope.reselectComponents();

    assertThat(outer.hasEntryFor(agent.getAttributes())).isTrue();
    assertThat(outerFirst.get()).isSameAs(innerSecond.get()).isEqualTo("seine");
    assertThat(outerSecond.get()).isSameAs(innerFirst.get()).isEqualTo("seine");

    agent.getAttributes().put("port", "C");
    scope.reselectComponents();

    assertThat(outer.hasEntryFor(agent.getAttributes())).isFalse();
    assertThatThrownBy(outerFirst::get)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("test agent")
      .hasMessageContaining("gear")
      .hasMessageContaining("trawl")
      .hasMessageContaining("ComponentSelector");
  }

  @Test
  void aVaryingReadFailsOnlyOnTheThreadBuildingAComponent() throws Exception {
    final var selector = selectedBy("gear", entry("trawl", object("trawl")));
    final var selection = resolve(selector, scope);
    final var otherSelection = resolve(selector, otherScope);
    final var building = new CountDownLatch(1);
    final var continueBuild = new CountDownLatch(1);
    final var factory = new ReadingFactory(() -> {
      building.countDown();
      try {
        if (!continueBuild.await(10, SECONDS)) {
          throw new IllegalStateException("Timed out waiting to read");
        }
      } catch (final InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException(exception);
      }
      return selection.get();
    });

    try (final var executor = Executors.newSingleThreadExecutor()) {
      final var failure = executor.submit(() ->
        org.assertj.core.api.Assertions.catchThrowable(() ->
          resolve(factory, scope)
        )
      );
      try {
        assertThat(building.await(10, SECONDS)).isTrue();
        assertThat(otherSelection.get()).isEqualTo("trawl");
      } finally {
        continueBuild.countDown();
      }

      assertThat(failure.get(10, SECONDS))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ReadingFactory")
        .hasMessageContaining("ComponentSelector")
        .hasMessageContaining("gear");
      assertThat(executor.submit(selection::get).get(10, SECONDS)).isEqualTo(
        "trawl"
      );
    }
  }

  private AgentScope<TestAgent> scopeOf(final TestAgent testAgent) {
    return AgentScope.of(SimulationScope.of(simulation), testAgent);
  }

  @Getter
  private static final class TestAgent implements Agent {

    private final EventManager eventManager = new SimpleEventManager();
    private final Components factoryComponents = new Components();
    private final Map<String, Object> attributes = new HashMap<>(
      Map.of("gear", "trawl", "port", "A")
    );

    @Override
    public String toString() {
      return "test agent";
    }
  }

  @Getter
  @RequiredArgsConstructor
  static final class InputFactory<S extends Scope> extends DerivedLevelFactory<
    S,
    Supplier<String>
  > {

    private final ComponentSource<? super S, String> input;

    @Override
    protected Supplier<String> newInstance(final S scope) {
      return resolve(input, scope)::get;
    }
  }

  @RequiredArgsConstructor
  private static final class ReadingFactory
    extends AgentLevelFactory<Object, String>
  {

    private final Supplier<String> selection;

    @Override
    protected String newInstance(final AgentScope<Object> scope) {
      return selection.get();
    }
  }
}
