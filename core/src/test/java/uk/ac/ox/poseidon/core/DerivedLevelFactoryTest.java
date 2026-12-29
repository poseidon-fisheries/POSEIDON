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
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.junit.jupiter.api.Test;

/**
 * A derived factory reads its inputs from the bean properties typed in its
 * own scope variable, whether held directly, in a collection or in a map, and
 * refuses factory-typed properties whose scope argument says neither input
 * nor held child.
 */
class DerivedLevelFactoryTest {

  @Test
  void aCollectionOfFactoriesInTheScopeVariableIsAnInput() {
    assertThat(
      inputReadMethodNamesOf(CollectionInputFactory.class)
    ).containsExactly("getInputs");
  }

  @Test
  void aMapOfFactoriesInTheScopeVariableIsAnInput() {
    assertThat(inputReadMethodNamesOf(MapInputFactory.class)).containsExactly(
      "getInputs"
    );
  }

  @Test
  void aCollectionOfFactoriesWithAParameterisedScopeIsAnInput() {
    assertThat(
      inputReadMethodNamesOf(CollectionScopedFactory.class)
    ).containsExactly("getChildFactories");
  }

  @Test
  void aPropertyThatIsNotAFactoryIsNotAnInput() {
    assertThat(inputReadMethodNamesOf(PlainPropertyFactory.class)).isEmpty();
  }

  @Test
  void aDirectSourceInTheScopeVariableIsAnInput() {
    assertThat(
      inputReadMethodNamesOf(DirectInputFactory.class)
    ).containsExactly("getInput");
  }

  @Test
  void aDirectFactoryWithAConcreteScopeIsHeld() {
    assertThat(inputReadMethodNamesOf(DirectHeldFactory.class)).isEmpty();
  }

  @Test
  void aCollectionWithAnUntypedFactoryElementIsRefused() {
    assertThatThrownBy(() -> new CollectionUntypedFactory())
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(CollectionUntypedFactory.class.getName())
      .hasMessageContaining("inputs");
  }

  @Test
  @SuppressWarnings({ "rawtypes", "unchecked" })
  void inputsAtLevelsNeitherOfWhichIsNarrowerAreRefused() {
    final DerivedLevelFactory factory = new TwoScopesFactory(
      new LeftLevelFactory() {},
      new RightLevelFactory() {}
    );

    assertThatThrownBy(() -> factory.level())
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("neither of which is narrower");
  }

  @Test
  void aFactoryInsideARecordIsRefusedAtConstruction() {
    assertThatThrownBy(RecordInputFactory::new)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(RecordInputFactory.class.getName())
      .hasMessageContaining("wrapper");
  }

  @Test
  void anErasedCollectionIsRefusedAtConstruction() {
    assertThatThrownBy(RawInputFactory::new)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(RawInputFactory.class.getName())
      .hasMessageContaining("inputs");
  }

  @Test
  void aFactoryInAMapKeyIsRefusedAtConstruction() {
    assertThatThrownBy(MapKeyFactory::new)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(MapKeyFactory.class.getName())
      .hasMessageContaining("entries");
  }

  @Test
  void aNarrowerScopeIsRefusedAtConstruction() {
    assertThatThrownBy(NarrowScopeFactory<SimulationScope<Void>>::new)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(NarrowScopeFactory.class.getName())
      .hasMessageContaining("SimulationLevelFactory");
  }

  @Test
  void anInheritedNarrowerScopeIsRefusedByTheBuilder() {
    assertThatThrownBy(() -> InheritedNarrowScopeFactory.builder().build())
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining(InheritedNarrowScopeFactory.class.getName())
      .hasMessageContaining("SimulationLevelFactory");
  }

  private static List<String> inputReadMethodNamesOf(
    final Class<? extends DerivedLevelFactory<?, ?>> factoryClass
  ) {
    return DerivedLevelFactory.inputReadMethodsOf(factoryClass)
      .stream()
      .map(Method::getName)
      .toList();
  }

  @SuppressWarnings("unused")
  static final class CollectionInputFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final List<Factory<? super Scope, ?>> inputs = List.of();

    public List<Factory<? super Scope, ?>> getInputs() {
      return inputs;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class MapInputFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final Map<String, Factory<? super Scope, ?>> inputs = Map.of();

    public Map<String, Factory<? super Scope, ?>> getInputs() {
      return inputs;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class CollectionScopedFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final List<Factory<? super SimulationScope<?>, ?>> childFactories =
      List.of();

    public List<Factory<? super SimulationScope<?>, ?>> getChildFactories() {
      return childFactories;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class PlainPropertyFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    public String getName() {
      return "plain";
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class DirectInputFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final ComponentSource<? super Scope, ?> input = globally(
      new Object()
    );

    public ComponentSource<? super Scope, ?> getInput() {
      return input;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class DirectHeldFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final Factory<? super SchedulingScope, ?> childFactory = globally(
      new Object()
    );

    public Factory<? super SchedulingScope, ?> getChildFactory() {
      return childFactory;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class CollectionUntypedFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    private final List<Factory<?, ?>> inputs = List.of();

    public List<Factory<?, ?>> getInputs() {
      return inputs;
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  record Wrapper(Factory<Scope, ?> factory) {}

  static final class RecordInputFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    public Wrapper getWrapper() {
      return new Wrapper(null);
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  static final class RawInputFactory
    extends DerivedLevelFactory<Scope, Object>
  {

    @SuppressWarnings("rawtypes")
    public List getInputs() {
      return List.of();
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  static final class MapKeyFactory extends DerivedLevelFactory<Scope, Object> {

    public Map<Factory<Scope, ?>, String> getEntries() {
      return Map.of();
    }

    @Override
    protected Object newInstance(final Scope scope) {
      return new Object();
    }
  }

  @NoArgsConstructor
  @SuperBuilder(toBuilder = true, builderMethodName = "")
  static class NarrowScopeFactory<S extends SimulationScope<?>> extends DerivedLevelFactory<
    S,
    Object
  > {

    @Override
    protected Object newInstance(final S scope) {
      return new Object();
    }
  }

  @SuperBuilder(toBuilder = true)
  static final class InheritedNarrowScopeFactory
    extends NarrowScopeFactory<SimulationScope<Void>> {}

  private abstract static class LeftScope extends Scope {}

  private abstract static class RightScope extends Scope {}

  private abstract static class LeftLevelFactory
    extends ComponentFactory<LeftScope, LeftScope, Object>
  {

    @Override
    protected Class<LeftScope> level() {
      return LeftScope.class;
    }

    @Override
    protected Object newInstance(final LeftScope scope) {
      return new Object();
    }
  }

  private abstract static class RightLevelFactory
    extends ComponentFactory<RightScope, RightScope, Object>
  {

    @Override
    protected Class<RightScope> level() {
      return RightScope.class;
    }

    @Override
    protected Object newInstance(final RightScope scope) {
      return new Object();
    }
  }

  @SuppressWarnings("unused")
  static final class TwoScopesFactory<S extends Scope> extends DerivedLevelFactory<
    S,
    Object
  > {

    private final Factory<? super S, ?> leftInput;
    private final Factory<? super S, ?> rightInput;

    TwoScopesFactory(
      final Factory<? super S, ?> leftInput,
      final Factory<? super S, ?> rightInput
    ) {
      this.leftInput = leftInput;
      this.rightInput = rightInput;
    }

    public Factory<? super S, ?> getLeftInput() {
      return leftInput;
    }

    public Factory<? super S, ?> getRightInput() {
      return rightInput;
    }

    @Override
    protected Object newInstance(final S scope) {
      return new Object();
    }
  }
}
