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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.utils.Factories.pair;

import java.util.function.Function;
import lombok.EqualsAndHashCode;
import lombok.Value;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;

/**
 * A factory's level is declared by its base class, or derived by a relative
 * factory from the inputs typed in its scope variable, ignoring the children
 * it holds. A product is asked for with a scope at least as narrow as its
 * factory's level, and its build receives a scope of exactly that level.
 */
class LevelsTest {

  private final Simulation first = newSimulation();
  private final Simulation second = newSimulation();
  private final SimulationScope<Void> firstScope = SimulationScope.of(first);
  private final SimulationScope<Void> secondScope = SimulationScope.of(second);

  private static Simulation newSimulation() {
    return Scenario.builder()
      .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
      .build()
      .startNewSimulation();
  }

  @AfterEach
  void finish() {
    first.finish();
    second.finish();
  }

  // The compiler refuses a wider scope; a description wired without types,
  // as YAML is, reaches the factory raw.
  @Test
  @SuppressWarnings({ "rawtypes", "unchecked" })
  void aProductAskedForWithAWiderScopeIsRefused() {
    final Factory factory = new SimulationProductFactory();

    assertThatThrownBy(() -> resolve(factory, GLOBAL_SCOPE).get())
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(SimulationProductFactory.class.getName());
  }

  @Test
  @SuppressWarnings({ "rawtypes", "unchecked" })
  void resolvingAnInputAtAWiderScopeIsRefused() {
    final ComponentSource input = new SimulationProductFactory();

    assertThatThrownBy(() -> resolve(input, GLOBAL_SCOPE))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(SimulationProductFactory.class.getName())
      .hasMessageContaining("wider Scope");
  }

  @Test
  void resolvingAnUnknownSourceIsRefused() {
    final ComponentSource<Scope, Object> source = new ComponentSource<>() {};

    assertThatThrownBy(() -> resolve(source, GLOBAL_SCOPE))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Unknown component source");
  }

  @Test
  void aBuildReceivesAScopeOfExactlyItsLevel() {
    assertThat(
      new SimulationProductFactory().get(new SchedulingScope(firstScope))
    ).isEqualTo(new Product(SimulationScope.class));
  }

  @Test
  void aContextLevelFactoryBuildsAndStoresInEachAskingScope() {
    final var bow = new TestContextScope(firstScope, "bow");
    final var stern = new TestContextScope(firstScope, "stern");
    final var factory = new ContextProductFactory();

    final var bowProduct = factory.get(bow);
    final var sternProduct = factory.get(stern);

    assertThat(factory.get(bow)).isSameAs(bowProduct);
    assertThat(factory.get(stern)).isSameAs(sternProduct);
    assertThat(sternProduct).isNotSameAs(bowProduct);
    assertThat(bowProduct.apply(1)).isEqualTo("bow:1");
    assertThat(sternProduct.apply(2)).isEqualTo("stern:2");
  }

  @Test
  void derivedFactoriesKeepTheAskingScopeThroughNestedInputs() {
    final var firstAgent = mock(Agent.class);
    final var secondAgent = mock(Agent.class);
    when(firstAgent.getFactoryComponents()).thenReturn(new Components());
    when(secondAgent.getFactoryComponents()).thenReturn(new Components());
    final var firstAgentScope = AgentScope.of(firstScope, firstAgent);
    final var secondAgentScope = AgentScope.of(firstScope, secondAgent);
    final var factory = pair(
      pair(new ContextProductFactory(), new GlobalProductFactory()),
      new SimulationProductFactory()
    );

    final var firstProduct = resolve(factory, firstAgentScope).get();
    final var secondProduct = resolve(factory, secondAgentScope).get();

    assertThat(firstProduct).isSameAs(resolve(factory, firstAgentScope).get());
    assertThat(secondProduct).isNotSameAs(firstProduct);
    assertThat(resolve(factory, firstScope).get()).isNotSameAs(firstProduct);
    assertThat(secondProduct.getSecond()).isSameAs(firstProduct.getSecond());
    java.lang.ref.Reference.reachabilityFence(firstAgent);
    java.lang.ref.Reference.reachabilityFence(secondAgent);
  }

  @Test
  void aSimulationLevelFactoryContextualisesWithVoidFromANarrowerScope() {
    final var narrowerScope = new TestContextScope(firstScope, "bow");
    final var factory = new VoidContextProductFactory();

    final var product = resolve(factory, narrowerScope).get();

    assertThat(product).isSameAs(resolve(factory, firstScope).get());
    assertThat(product.apply(1)).isEqualTo("null:1");
  }

  @Test
  void aDerivedFactoryWithNoInputIsGlobal() {
    final DerivedProductFactory<Scope> factory = new DerivedProductFactory<>(
      null,
      null
    );

    assertThat(resolve(factory, firstScope).get())
      .isSameAs(resolve(factory, secondScope).get())
      .isEqualTo(new Product(Scope.class));
  }

  @Test
  void aDerivedFactoryTakesTheLevelOfItsNarrowestInput() {
    final DerivedProductFactory<SimulationScope<?>> factory =
      new DerivedProductFactory<>(
        new DerivedProductFactory<>(new SimulationProductFactory(), null),
        null
      );

    assertThat(resolve(factory, firstScope).get())
      .isSameAs(resolve(factory, firstScope).get())
      .isNotSameAs(resolve(factory, secondScope).get())
      .isEqualTo(new Product(SimulationScope.class));
  }

  @Test
  void aDerivedFactoryIgnoresTheLevelOfAChildItHolds() {
    final DerivedProductFactory<Scope> factory = new DerivedProductFactory<>(
      new GlobalProductFactory(),
      new SimulationProductFactory()
    );

    assertThat(resolve(factory, firstScope).get()).isSameAs(
      resolve(factory, secondScope).get()
    );
  }

  @Test
  void aDerivedFactoryWithAnInputThatIsNotAComponentFactoryIsRefused() {
    final DerivedProductFactory<SimulationScope<?>> factory =
      new DerivedProductFactory<>(
        new Factory<SimulationScope<?>, Object>() {},
        null
      );

    assertThatThrownBy(() -> resolve(factory, firstScope))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("getInput")
      .hasMessageContaining(DerivedProductFactory.class.getName())
      .hasMessageContaining(
        "neither a ComponentFactory nor a ComponentSelector"
      );
  }

  @Test
  void aChildTypedWithNoScopeIsRefusedNamingItsClassAndProperty() {
    assertThatThrownBy(() ->
      resolve(new UntypedChildFactory(), firstScope).get()
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(UntypedChildFactory.class.getName())
      .hasMessageContaining("child");
  }

  /** Says the class of the scope its build received. */
  @Value
  static final class Product {

    Class<? extends Scope> scopeClass;
  }

  static final class GlobalProductFactory extends GlobalLevelFactory<Product> {

    @Override
    protected Product newInstance(final Scope scope) {
      return new Product(scope.getClass());
    }
  }

  static final class SimulationProductFactory
    extends SimulationLevelFactory<Product>
  {

    @Override
    protected Product newInstance(final SimulationScope<Void> scope) {
      return new Product(scope.getClass());
    }
  }

  @EqualsAndHashCode(callSuper = true)
  static final class TestContextScope extends SimulationScope<String> {

    private final Components factoryComponents = new Components();

    TestContextScope(final SimulationScope<?> scope, final String context) {
      super(scope, () -> context);
    }

    @Override
    protected Components getFactoryComponents() {
      return factoryComponents;
    }
  }

  static final class ContextProductFactory
    extends ContextLevelFactory<Object, Function<Integer, String>>
  {

    @Override
    protected Function<Integer, String> newInstance(
      final SimulationScope<Object> scope
    ) {
      return contextualised(
        scope,
        globalReporter((context, argument) ->
          "%s:%d".formatted(context, argument)
        )
      );
    }
  }

  static final class VoidContextProductFactory
    extends SimulationLevelFactory<Function<Integer, String>>
  {

    @Override
    protected Function<Integer, String> newInstance(
      final SimulationScope<Void> scope
    ) {
      return contextualised(
        scope,
        globalReporter((context, argument) ->
          "%s:%d".formatted(context, argument)
        )
      );
    }
  }

  /** Builds its input, if any, and never its held child. */
  static final class DerivedProductFactory<S extends Scope> extends DerivedLevelFactory<
    S,
    Product
  > {

    private final Factory<? super S, ?> input;
    private final Factory<? super SchedulingScope, ?> childFactory;

    DerivedProductFactory(
      final Factory<? super S, ?> input,
      final Factory<? super SchedulingScope, ?> childFactory
    ) {
      this.input = input;
      this.childFactory = childFactory;
    }

    public Factory<? super S, ?> getInput() {
      return input;
    }

    public Factory<? super SchedulingScope, ?> getChildFactory() {
      return childFactory;
    }

    @Override
    protected Product newInstance(final S scope) {
      if (input != null) {
        resolve(input, scope).get();
      }
      return new Product(scope.getClass());
    }
  }

  /** Holds a child whose type cannot tell an input from a held child. */
  static final class UntypedChildFactory
    extends DerivedLevelFactory<Scope, Product>
  {

    private final Factory<?, ?> child = new GlobalProductFactory();

    public Factory<?, ?> getChild() {
      return child;
    }

    @Override
    protected Product newInstance(final Scope scope) {
      return new Product(scope.getClass());
    }
  }
}
