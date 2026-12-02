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

import java.util.function.Function;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;

/**
 * A factory generic in its agent, typed on {@code Object}, builds for vessels:
 * once for each vessel, contextualising with that vessel.
 */
class GenericAgentLevelFactoryTest {

  // Kept in fields: a scope holds its agent weakly
  private final Vessel firstVessel = newVessel();
  private final Vessel secondVessel = newVessel();
  private final SimulationScope<?> simulationScope = mock(
    SimulationScope.class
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
    final Components store = new Components();
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(store);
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
