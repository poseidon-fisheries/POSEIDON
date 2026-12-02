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

package uk.ac.ox.poseidon.fishing.choices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.choices.Factories.greedyPicker;
import static uk.ac.ox.poseidon.fishing.choices.Factories.randomPicker;

import ec.util.MersenneTwisterFast;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class GreedyPickerFactoryTest {

  private final Simulation simulation = simulation();
  private final Vessel vesselA = newVessel();
  private final AgentScope<Vessel> scopeA = AgentScope.of(
    SimulationScope.of(simulation),
    vesselA
  );
  private final Vessel vesselB = newVessel();
  private final AgentScope<Vessel> scopeB = AgentScope.of(
    SimulationScope.of(simulation),
    vesselB
  );

  private static Simulation simulation() {
    final Simulation simulation = mock(Simulation.class);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    simulation.random = new MersenneTwisterFast(0);
    return simulation;
  }

  private static Vessel newVessel() {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    return vessel;
  }

  private static final class OptionValuesFactory
    extends GlobalLevelFactory<OptionValues<String>>
  {

    @Override
    protected OptionValues<String> newInstance(final Scope scope) {
      return consumer -> {
        consumer.accept("A", 1.0);
        consumer.accept("B", 3.0);
      };
    }
  }

  @Test
  void givesOnePickerPerVessel() {
    final GreedyPickerFactory<Vessel, String> factory = greedyPicker(
      new OptionValuesFactory(),
      constant(true)
    );

    assertThat(resolve(factory, scopeA).get())
      .isNotNull()
      .isSameAs(resolve(factory, scopeA).get());
    assertThat(resolve(factory, scopeA).get()).isNotSameAs(
      resolve(factory, scopeB).get()
    );
    assertThat(resolve(factory, scopeA).get().apply(null, null)).contains("B");
  }

  @Test
  void eachVesselsGreedyPickerTestsEligibilityForThatVessel() {
    final GreedyPickerFactory<Vessel, String> factory = greedyPicker(
      new OptionValuesFactory(),
      globalReporter(
        (final Vessel vessel, final String option) ->
          vessel == vesselA || !option.equals("B")
      )
    );

    assertThat(resolve(factory, scopeA).get().apply(null, null)).contains("B");
    assertThat(resolve(factory, scopeB).get().apply(null, null)).contains("A");
  }

  @Test
  void eachVesselsRandomPickerReadsTheCandidatesOfThatVessel() {
    final RandomPickerFactory<Vessel, String> factory = randomPicker(
      globalReporter((final Vessel vessel, final Object argument) ->
        vessel == vesselA ? List.of("A") : List.of("B")
      )
    );

    assertThat(resolve(factory, scopeA).get().apply(null, null)).contains("A");
    assertThat(resolve(factory, scopeB).get().apply(null, null)).contains("B");
  }
}
