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
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.Factories.mapLookup;
import static uk.ac.ox.poseidon.core.functions.Factories.other;
import static uk.ac.ox.poseidon.core.predicates.Factories.condition;
import static uk.ac.ox.poseidon.core.predicates.logical.Factories.not;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.dateTimeIsBefore;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dayOfWeek;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.windows.Factories.dailyTimeWindow;

import com.google.common.collect.Maps;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;
import uk.ac.ox.poseidon.core.time.TimeFactory;

class ReporterFactoryTest {

  private final Scenario scenario = Scenario.builder()
    .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
    .build();
  private final Simulation simulation = scenario.startNewSimulation();
  private final Simulation otherSimulation = scenario.startNewSimulation();
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);
  private final TestAgent agent = new TestAgent("agent A", "small");
  private final TestAgent otherAgent = new TestAgent("agent B", "large");
  private final SizeFactory size = new SizeFactory();

  @AfterEach
  void finish() {
    simulation.finish();
    otherSimulation.finish();
  }

  @Test
  void answersAboutTheAgentItIsAskedAbout() {
    build(size, agent);
    build(size, otherAgent);
    final var reporter = resolve(new LookupFactory(size), scope).get();

    assertThat(reporter.apply(agent, null)).isEqualTo("small");
    assertThat(reporter.apply(otherAgent, null)).isEqualTo("large");
    assertThat(
      resolve(other(new LookupFactory(size)), scope)
        .get()
        .apply(agent, otherAgent)
    ).isEqualTo("large");
  }

  @Test
  void followsTheCurrentSelectionOfTheAgentItIsAskedAbout() {
    final var selector = selectedBy(
      "size",
      entry("small", new NamedFactory("rowing boat")),
      entry("large", new NamedFactory("trawler"))
    );
    build(selector, agent);
    build(selector, otherAgent);
    final var reporter = resolve(new LookupFactory(selector), scope).get();

    assertThat(reporter.apply(agent, null)).isEqualTo("rowing boat");
    assertThat(reporter.apply(otherAgent, null)).isEqualTo("trawler");

    agent.attributes.put("size", "large");
    // The selection has not followed the attribute yet
    assertThat(reporter.apply(agent, null)).isEqualTo("rowing boat");

    AgentScope.of(scope, agent).reselectComponents();

    assertThat(reporter.apply(agent, null)).isEqualTo("trawler");
  }

  @Test
  void anAgentWithoutTheComponentStopsTheRunAndIsGivenNothing() {
    build(size, agent);
    final var reporter = resolve(new LookupFactory(size), scope).get();

    assertThatThrownBy(() -> reporter.apply(otherAgent, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("agent B")
      .hasMessageContaining(SizeFactory.class.getName())
      .hasMessageContaining("additional components")
      .hasMessageContaining("ask only agents that have it");
    assertThat(size.buildCount).isEqualTo(1);
  }

  @Test
  void anAgentThatNeverResolvedTheSelectorStopsTheRun() {
    final var selector = selectedBy("size", entry("small", size));
    final var reporter = resolve(new LookupFactory(selector), scope).get();

    assertThatThrownBy(() -> reporter.apply(agent, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("agent A")
      .hasMessageContaining(selector.toString());
    assertThat(size.buildCount).isZero();
  }

  @Test
  void aSelectorWithoutAMatchNamesTheAttributeThatDidNotMatch() {
    agent.attributes.put("hull", "steel");
    final var selector = selectedBy(
      "size",
      entry("small", selectedBy("hull", entry("wood", size)))
    );
    build(selector, agent);
    final var reporter = resolve(new LookupFactory(selector), scope).get();

    assertThatThrownBy(() -> reporter.apply(agent, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("agent A")
      .hasMessageContaining(selector.toString())
      .hasMessageContaining("attribute hull = steel")
      .hasMessageNotContaining("small");
  }

  @Test
  void aFactoryWhoseProductIsASelectorsSupplierGivesThatSupplier() {
    final var factory = new SelectionFactory(
      selectedBy("size", entry("small", size))
    );
    build(factory, agent);

    final Object component = agent.factoryComponents.getCurrentComponent(
      factory
    );

    assertThat(component).isSameAs(agent.factoryComponents.get(factory));
  }

  static Stream<Arguments> sourcesThatAreNotAnAgents() {
    final String belongsToRuns = "shared by a run or by every run";
    final String dependsOnWhoAsks = "depends on who asks";
    return Stream.of(
      arguments(globally("global"), belongsToRuns),
      arguments(new RunFactory(), belongsToRuns),
      arguments(new AskersFactory(), dependsOnWhoAsks),
      arguments(
        new DerivedFactory<>(List.of(new AskersFactory())),
        dependsOnWhoAsks
      ),
      arguments(
        new DerivedFactory<AgentScope<TestAgent>>(
          List.of(new SizeFactory(), new AskersFactory())
        ),
        dependsOnWhoAsks
      )
    );
  }

  @ParameterizedTest
  @MethodSource("sourcesThatAreNotAnAgents")
  void refusesASourceThatIsNotAnAgentsWhenBuilt(
    final ComponentSource<? super AgentScope<TestAgent>, String> source,
    final String reason
  ) {
    final var selector = selectedBy(
      "size",
      entry("small", size),
      entry("large", selectedBy("size", entry("large", source)))
    );

    Stream.<ComponentSource<? super AgentScope<TestAgent>, String>>of(
      source,
      selector
    ).forEach(refusedSource ->
      assertThatThrownBy(() -> resolve(new LookupFactory(refusedSource), scope))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(source.getClass().getName())
        .hasMessageContaining(reason)
    );
  }

  @Test
  void looksUpADerivedComponentThatIsAnAgents() {
    final var derived = new DerivedFactory<AgentScope<TestAgent>>(
      List.of(size)
    );
    build(derived, agent);

    assertThat(
      resolve(new LookupFactory(derived), scope).get().apply(agent, null)
    ).isEqualTo("derived");
  }

  @Test
  void refusesAFixedInputWhoseLevelDependsOnWhoAsks() {
    final var factory = new FixedInputFactory(new AskersFactory());

    assertThatThrownBy(() -> resolve(factory, scope))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(AskersFactory.class.getName())
      .hasMessageContaining("depends on who asks");
  }

  @Test
  void refusesAFixedInputThatIsAnAgents() {
    final var factory = new FixedInputFactory(
      new PlainlyScopedAgentsFactory(size)
    );

    Stream.of(scope, AgentScope.of(scope, agent)).forEach(askingScope ->
      assertThatThrownBy(() -> resolve(factory, askingScope))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(PlainlyScopedAgentsFactory.class.getName())
        .hasMessageContaining("is an agent's")
    );
    assertThat(size.buildCount).isZero();
  }

  @Test
  void sourcesLookedUpFromACollectionDoNotCountTowardsTheLevel() {
    final var factory = new ListLookupFactory(List.of(size));
    build(size, agent);

    assertThat(resolve(factory, scope).get())
      .isSameAs(resolve(factory, AgentScope.of(scope, agent)).get())
      .isSameAs(resolve(factory, Scope.GLOBAL_SCOPE).get());
    assertThat(
      resolve(factory, scope).get().apply(agent, null)
    ).containsExactly("small");
  }

  @Test
  void withNoInputOfTheRunEveryRunSharesIt() {
    final var factory = new LookupFactory(size);

    assertThat(resolve(factory, scope).get())
      .isSameAs(resolve(factory, AgentScope.of(scope, agent)).get())
      .isSameAs(resolve(factory, SimulationScope.of(otherSimulation)).get());
  }

  @Test
  void withAnInputOfTheRunEachRunHasItsOwn() {
    assertIsTheRuns(new FixedInputFactory(clock()));
  }

  @Test
  void whatIsDerivedFromTheRunsReporterIsTheRunsToo() {
    assertIsTheRuns(not(new FixedInputFactory(clock())));
  }

  @Test
  void eachRunReadsItsOwnClock() {
    final Simulation laterSimulation = scenario
      .withStartingDateTime(LocalDateTime.of(2001, 1, 1, 0, 0))
      .startNewSimulation();
    final SimulationScope<Void> laterScope = SimulationScope.of(
      laterSimulation
    );
    final var now = now();
    final var isNotBefore2001 = not(
      condition(
        now,
        dateTimeIsBefore(constant(new DateTimeFactory(2001, 1, 1, 0, 0, 0)))
      )
    );

    assertIsTheRuns(now);
    assertIsTheRuns(isNotBefore2001);
    assertThat(resolve(now, scope).get().apply(null, null)).isEqualTo(
      LocalDateTime.of(2000, 1, 1, 0, 0)
    );
    assertThat(resolve(now, laterScope).get().apply(null, null)).isEqualTo(
      LocalDateTime.of(2001, 1, 1, 0, 0)
    );
    assertThat(
      resolve(isNotBefore2001, scope).get().apply(null, null)
    ).isFalse();
    assertThat(
      resolve(isNotBefore2001, laterScope).get().apply(null, null)
    ).isTrue();
    laterSimulation.finish();
  }

  @Test
  void aTimeWindowOverTheRunsReporterIsTheRuns() {
    final Map<DayOfWeek, LocalTime> openingTimes = Maps.toMap(
      EnumSet.allOf(DayOfWeek.class),
      day -> LocalTime.of(day == DayOfWeek.SUNDAY ? 8 : 6, 0)
    );

    assertIsTheRuns(
      dailyTimeWindow(
        mapLookup(dayOfWeek(), globally(openingTimes)),
        constant(new TimeFactory(18, 0, 0))
      )
    );
  }

  private void assertIsTheRuns(final Factory<? super Scope, ?> factory) {
    final Object product = resolve(factory, scope).get();

    assertThat(product)
      .isSameAs(resolve(factory, AgentScope.of(scope, agent)).get())
      .isNotSameAs(resolve(factory, SimulationScope.of(otherSimulation)).get());
    assertThatThrownBy(() -> resolve(factory, Scope.GLOBAL_SCOPE)).isInstanceOf(
      IllegalArgumentException.class
    );
  }

  private void build(
    final ComponentSource<? super AgentScope<TestAgent>, ?> source,
    final TestAgent owner
  ) {
    resolve(source, AgentScope.of(scope, owner));
  }

  @Getter
  static final class TestAgent implements Agent {

    private final EventManager eventManager = new SimpleEventManager();
    private final Components factoryComponents = new Components();
    private final Map<String, Object> attributes = new HashMap<>();
    private final String label;

    TestAgent(final String label, final String size) {
      this.label = label;
      attributes.put("size", size);
    }
  }

  /** Reports the asked agent's component. */
  @Getter
  @RequiredArgsConstructor
  static final class LookupFactory
    extends ReporterFactory<TestAgent, Object, String>
  {

    private final ComponentSource<
      ? super AgentScope<TestAgent>,
      String
    > component;

    @Override
    protected Reporter<TestAgent, Object, String> newInstance(
      final Scope scope
    ) {
      final Function<TestAgent, String> componentOfAgent = componentFromContext(
        component
      );
      return (context, _) -> componentOfAgent.apply(context);
    }
  }

  /** Reports the asked agent's components. */
  @Getter
  @RequiredArgsConstructor
  static final class ListLookupFactory
    extends ReporterFactory<TestAgent, Object, List<String>>
  {

    private final List<
      ComponentSource<? super AgentScope<TestAgent>, String>
    > components;

    @Override
    protected Reporter<TestAgent, Object, List<String>> newInstance(
      final Scope scope
    ) {
      final List<Function<TestAgent, String>> componentsOfAgent = components
        .stream()
        .map(ListLookupFactory::lookUp)
        .toList();
      return (context, _) ->
        componentsOfAgent
          .stream()
          .map(component -> component.apply(context))
          .toList();
    }

    private static Function<TestAgent, String> lookUp(
      final ComponentSource<? super AgentScope<TestAgent>, String> source
    ) {
      return componentFromContext(source);
    }
  }

  /** Accepts any scope, though its input makes its product an agent's. */
  @Getter
  @RequiredArgsConstructor
  static final class PlainlyScopedAgentsFactory
    extends DerivedLevelFactory<Scope, String>
  {

    private final Factory<? super AgentScope<TestAgent>, ?> input;

    @Override
    protected String newInstance(final Scope scope) {
      return "an agent's";
    }
  }

  /** Its product is the supplier of a selector's current selection. */
  @RequiredArgsConstructor
  static final class SelectionFactory
    extends AgentLevelFactory<Object, Supplier<String>>
  {

    private final ComponentSelector<Object, String> selector;

    @Override
    protected Supplier<String> newInstance(final AgentScope<Object> scope) {
      return resolve(selector, scope);
    }
  }

  /** Reports whether it holds its input. */
  @Getter
  @RequiredArgsConstructor
  static final class FixedInputFactory
    extends ReporterFactory<Object, Object, Boolean>
  {

    private final Factory<? super SimulationScope<?>, ?> input;

    @Override
    protected Reporter<Object, Object, Boolean> newInstance(final Scope scope) {
      final Object component = resolve(input, scope).get();
      return (_, _) -> component != null;
    }
  }

  static final class SizeFactory extends AgentLevelFactory<Object, String> {

    private int buildCount;

    @Override
    protected String newInstance(final AgentScope<Object> scope) {
      buildCount++;
      return (String) scope.getAttributes().get("size");
    }
  }

  @RequiredArgsConstructor
  static final class NamedFactory extends AgentLevelFactory<Object, String> {

    private final String name;

    @Override
    protected String newInstance(final AgentScope<Object> scope) {
      return name;
    }
  }

  static final class RunFactory extends SimulationLevelFactory<String> {

    @Override
    protected String newInstance(final SimulationScope<Void> scope) {
      return "the run's";
    }
  }

  static final class AskersFactory extends ContextLevelFactory<Object, String> {

    @Override
    protected String newInstance(final SimulationScope<Object> scope) {
      return "the asker's";
    }
  }

  @Getter
  @RequiredArgsConstructor
  static final class DerivedFactory<S extends Scope> extends DerivedLevelFactory<
    S,
    String
  > {

    private final List<Factory<? super S, String>> inputs;

    @Override
    protected String newInstance(final S scope) {
      return "derived";
    }
  }
}
