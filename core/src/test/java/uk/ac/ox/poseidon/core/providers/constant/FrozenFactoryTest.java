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

package uk.ac.ox.poseidon.core.providers.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.frozen;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Agent;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.HasAttributes;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;

/**
 * A frozen reporter is read once for each owner, and every component of that
 * owner given the same factory reads that one answer.
 */
class FrozenFactoryTest {

  private final AtomicInteger counter = new AtomicInteger(0);
  private final DrawFactory draw = new DrawFactory(counter);

  // Kept in fields: a scope holds its simulation and agent weakly
  private final Simulation simulation = Scenario.builder()
    .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
    .build()
    .startNewSimulation();
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );
  private final TestAgent trawler = new TestAgent(Map.of("gear", "OTB"));
  private final TestAgent seiner = new TestAgent(Map.of("gear", "PS"));
  private final AgentScope<TestAgent> trawlerScope = AgentScope.of(
    simulationScope,
    trawler
  );
  private final AgentScope<TestAgent> seinerScope = AgentScope.of(
    simulationScope,
    seiner
  );

  @AfterEach
  void finish() {
    simulation.finish();
  }

  @Test
  void twoComponentsGivenOneFrozenFactoryReadTheSameDraw() {
    final var frozenDraw = frozen(draw);

    final int first = resolve(
      new ReaderFactory<>(frozenDraw),
      trawlerScope
    ).get();
    final int second = resolve(
      new ReaderFactory<>(frozenDraw),
      trawlerScope
    ).get();

    assertThat(second).isEqualTo(first);
    assertThat(counter).hasValue(1);
  }

  @Test
  void twoFrozenFactoriesGiveTwoDraws() {
    final int first = resolve(
      new ReaderFactory<>(frozen(draw)),
      trawlerScope
    ).get();
    final int second = resolve(
      new ReaderFactory<>(frozen(draw)),
      trawlerScope
    ).get();

    assertThat(second).isNotEqualTo(first);
    assertThat(counter).hasValue(2);
  }

  @Test
  void eachAgentHasADrawOfItsOwn() {
    final var reader = new ReaderFactory<>(frozen(draw));

    assertThat(resolve(reader, trawlerScope).get()).isEqualTo(1);
    assertThat(resolve(reader, seinerScope).get()).isEqualTo(2);
  }

  @Test
  void theSimulationHasOneDrawForTheRun() {
    final var frozenDraw = frozen(draw);

    final var answer = resolve(frozenDraw, simulationScope).get();

    assertThat(resolve(frozenDraw, simulationScope).get()).isSameAs(answer);
    assertThat(answer.apply(null, null)).isEqualTo(1);
  }

  @Test
  void theReporterIsReadWithItsOwnerAsContext() {
    final var frozenGear = frozen(new GearFactory());

    assertThat(
      resolve(frozenGear, trawlerScope).get().apply(null, null)
    ).isEqualTo("OTB");
    assertThat(
      resolve(frozenGear, seinerScope).get().apply(null, null)
    ).isEqualTo("PS");
  }

  @Getter
  @RequiredArgsConstructor
  private static final class TestAgent implements Agent {

    private final EventManager eventManager = new SimpleEventManager();
    private final Components factoryComponents = new Components();
    private final Map<String, Object> attributes;
    private final String label = "test agent";
  }

  /** Gives the next count on each reading. */
  @RequiredArgsConstructor
  private static final class DrawFactory
    extends GlobalLevelFactory<Reporter<Object, Object, Integer>>
    implements ReporterFactory<Scope, Object, Object, Integer>
  {

    private final transient AtomicInteger counter;

    @Override
    protected Reporter<Object, Object, Integer> newInstance(final Scope scope) {
      return (context, argument) -> counter.incrementAndGet();
    }
  }

  /** Gives the gear attribute of its context. */
  private static final class GearFactory
    extends GlobalLevelFactory<Reporter<HasAttributes, Object, Object>>
    implements ReporterFactory<Scope, HasAttributes, Object, Object>
  {

    @Override
    protected Reporter<HasAttributes, Object, Object> newInstance(
      final Scope scope
    ) {
      return (context, argument) -> context.getAttributes().get("gear");
    }
  }

  /** A component of an agent reading its value at build. */
  @RequiredArgsConstructor
  private static final class ReaderFactory<A> extends AgentLevelFactory<
    A,
    Integer
  > {

    private final transient ReporterFactory<
      ? super AgentScope<A>,
      ? super A,
      ? super Void,
      Integer
    > value;

    @Override
    protected Integer newInstance(final AgentScope<A> scope) {
      return toSupplier(contextualised(scope, value)).get();
    }
  }
}
