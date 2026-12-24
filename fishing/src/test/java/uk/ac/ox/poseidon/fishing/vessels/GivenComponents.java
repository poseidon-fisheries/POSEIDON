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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.util.IdentityHashMap;
import java.util.Map;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

/** Gives mocked vessels the components their tests read. */
public final class GivenComponents {

  private static final Simulation SIMULATION = mock(Simulation.class);

  private GivenComponents() {}

  /** @return a scope in which the mocked vessel builds its components */
  public static AgentScope<Vessel> scopeOf(final Vessel vessel) {
    if (vessel.getFactoryComponents() == null) {
      when(vessel.getFactoryComponents()).thenReturn(new Components());
    }
    return AgentScope.of(SimulationScope.of(SIMULATION), vessel);
  }

  /** @return a source of the component given to the mocked vessel */
  public static <T> GivenComponent<T> componentGiving(
    final Vessel vessel,
    final T component
  ) {
    final var source = new GivenComponent<T>();
    source.giveTo(vessel, component);
    return source;
  }

  /** Builds a vessel's component, as its behaviour or specification would. */
  public static void build(
    final Vessel vessel,
    final ComponentSource<? super AgentScope<Vessel>, ?> source
  ) {
    resolve(source, scopeOf(vessel));
  }

  /** A source giving the components supplied by a test. */
  public static final class GivenComponent<T> extends AgentLevelFactory<
    Vessel,
    T
  > {

    private final Map<Vessel, T> components = new IdentityHashMap<>();

    /** Gives a mocked vessel its component before its first build. */
    public void giveTo(final Vessel vessel, final T component) {
      components.put(vessel, component);
    }

    @Override
    protected T newInstance(final AgentScope<Vessel> scope) {
      final Reporter<Vessel, Object, T> componentOfVessel = (vessel, _) ->
        components.get(vessel);
      return contextualised(scope, globalReporter(componentOfVessel)).apply(
        null
      );
    }
  }
}
