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
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Value;
import org.junit.jupiter.api.Test;

/**
 * Components end with their owner, running its teardowns in reverse order, and ended
 * components refuse every later use; a
 * finished simulation, with the products in its components, goes once nothing
 * references it, even though its scenario lives on.
 */
class ComponentsTest {

  private final ProductFactory factory = new ProductFactory();

  @Test
  void anEndedStoreRefusesEveryUse() {
    final Components components = new Components();
    components.put(factory, new Product(null));
    components.end();

    assertThatThrownBy(() -> components.contains(factory)).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(() -> components.get(factory)).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(() ->
      components.put(factory, new Product(null))
    ).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> components.addTeardown(() -> {})).isInstanceOf(
      IllegalStateException.class
    );
    assertThatThrownBy(components::end).isInstanceOf(
      IllegalStateException.class
    );
  }

  @Test
  void endingComponentsRunsTheirTeardownsInReverseOrderBeforeDroppingTheirProducts() {
    final Components components = new Components();
    final List<String> run = new ArrayList<>();
    components.put(factory, new Product(null));
    components.addTeardown(() -> run.add("first"));
    components.addTeardown(() -> {
      run.add("second");
      assertThat(components.contains(factory)).isTrue();
    });
    components.addTeardown(() -> run.add("third"));
    components.end();

    assertThat(run).containsExactly("third", "second", "first");
  }

  @Test
  void aFinishedSimulationRefusesToBuildMore() {
    final Simulation simulation = scenario().startNewSimulation();
    simulation.finish();

    assertThatThrownBy(() ->
      resolve(new ProductFactory(), SimulationScope.of(simulation)).get()
    ).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void aFinishedSimulationCanBeCollectedWhileItsScenarioLives()
    throws InterruptedException {
    final Scenario scenario = scenario();
    final WeakReference<Simulation> simulation = finishedSimulationOf(scenario);

    assertThat(isCollected(simulation)).isTrue();
    Reference.reachabilityFence(scenario);
  }

  private Scenario scenario() {
    return Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("product", factory)
      .build();
  }

  private static WeakReference<Simulation> finishedSimulationOf(
    final Scenario scenario
  ) {
    final Simulation simulation = scenario.startNewSimulation();
    simulation.finish();
    return new WeakReference<>(simulation);
  }

  @SuppressFBWarnings(
    value = "DM_GC",
    justification = "Collection is what the tests calling this check."
  )
  static boolean isCollected(final WeakReference<?> reference)
    throws InterruptedException {
    for (int i = 0; i < 100 && reference.get() != null; i++) {
      System.gc();
      Thread.sleep(10);
    }
    return reference.get() == null;
  }

  /** Holds its simulation, which goes only with the components keeping it. */
  @Value
  static final class Product {

    Simulation simulation;
  }

  static final class ProductFactory extends SimulationLevelFactory<Product> {

    @Override
    protected Product newInstance(final SimulationScope<Void> scope) {
      return new Product(scope.getSimulation());
    }
  }
}
