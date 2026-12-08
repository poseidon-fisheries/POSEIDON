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

package uk.ac.ox.poseidon.fishing.vessels;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.utils.Factories.pair;
import static uk.ac.ox.poseidon.geography.allocators.Factories.filteredAllocator;
import static uk.ac.ox.poseidon.geography.allocators.Factories.supplierAllocator;

import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * A factory generic in its agent, typed on {@code Object}, builds for vessels:
 * once for each vessel, contextualising with that vessel.
 */
class GenericAgentLevelFactoryTest {

  // Kept in fields: a scope holds its agent weakly
  private final Vessel firstVessel = newVessel();
  private final Vessel secondVessel = newVessel();
  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );
  private final AgentScope<Vessel> firstScope = AgentScope.of(
    simulationScope,
    firstVessel
  );
  private final AgentScope<Vessel> secondScope = AgentScope.of(
    simulationScope,
    secondVessel
  );

  private static Vessel newVessel() {
    final Components components = new Components();
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(components);
    when(vessel.getEventManager()).thenReturn(new SimpleEventManager());
    return vessel;
  }

  @Test
  void buildsOnceForEachVessel() {
    final ContextFunctionFactory factory = new ContextFunctionFactory();

    assertThat(resolve(factory, firstScope).get()).isSameAs(
      resolve(factory, firstScope).get()
    );
    assertThat(resolve(factory, firstScope).get()).isNotSameAs(
      resolve(factory, secondScope).get()
    );
  }

  @Test
  void contextualisesWithTheVesselItBuildsFor() {
    final ContextFunctionFactory factory = new ContextFunctionFactory();

    assertThat(resolve(factory, firstScope).get().apply(null)).isSameAs(
      firstVessel
    );
    assertThat(resolve(factory, secondScope).get().apply(null)).isSameAs(
      secondVessel
    );
  }

  @Test
  void filteredAllocatorInsideADerivedFactoryBuildsForEachVessel() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    final var firstHomeCell = new Cell(1, 2);
    final var secondHomeCell = new Cell(4, 2);
    when(firstVessel.getHomePortCell()).thenReturn(Optional.of(firstHomeCell));
    when(secondVessel.getHomePortCell()).thenReturn(
      Optional.of(secondHomeCell)
    );
    final Reporter<Vessel, Cell, Boolean> nearHome = (vessel, cell) ->
      vessel.getHomePortCell().orElseThrow().equals(cell);
    final var weights = supplierAllocator(3.0);
    final var factory = pair(
      filteredAllocator(weights, globalReporter(nearHome)),
      weights
    );

    final var firstProduct = resolve(factory, firstScope).get();
    final var secondProduct = resolve(factory, secondScope).get();

    assertThat(resolve(factory, firstScope).get()).isSameAs(firstProduct);
    assertThat(secondProduct.getFirst()).isNotSameAs(firstProduct.getFirst());
    assertThat(secondProduct.getSecond()).isSameAs(firstProduct.getSecond());
    assertThat(firstProduct.getFirst().applyAsDouble(firstHomeCell)).isEqualTo(
      3.0
    );
    assertThat(firstProduct.getFirst().applyAsDouble(secondHomeCell)).isNaN();
    assertThat(
      secondProduct.getFirst().applyAsDouble(secondHomeCell)
    ).isEqualTo(3.0);
    assertThat(secondProduct.getFirst().applyAsDouble(firstHomeCell)).isNaN();
  }

  /** Gives a function answering the context it was contextualised with. */
  private static final class ContextFunctionFactory
    extends AgentLevelFactory<Object, Function<Object, Object>>
  {

    @Override
    protected Function<Object, Object> newInstance(
      final AgentScope<Object> scope
    ) {
      return contextualised(scope, new ContextReporterFactory());
    }
  }

  /** Gives a reporter answering its context. */
  private static final class ContextReporterFactory
    extends GlobalLevelFactory<Reporter<Object, Object, Object>>
    implements ReporterFactory<Scope, Object, Object, Object>
  {

    @Override
    protected Reporter<Object, Object, Object> newInstance(final Scope scope) {
      return (context, argument) -> context;
    }
  }
}
