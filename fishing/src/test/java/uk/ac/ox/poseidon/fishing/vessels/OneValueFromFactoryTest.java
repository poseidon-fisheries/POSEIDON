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

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.providers.constant.Constant;

class OneValueFromFactoryTest {

  private final AtomicInteger counter = new AtomicInteger(0);

  private final OneValueFromFactory<Integer> factory =
    new OneValueFromFactory<>(new CountingFactory(counter));

  // Kept in fields: a scope holds its vessel weakly
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);
  private final SimulationScope<?> simulationScope = mock(
    SimulationScope.class
  );
  private final AgentScope<Vessel> scopeA = AgentScope.of(
    simulationScope,
    vessel
  );
  private final AgentScope<Vessel> scopeB = AgentScope.of(
    simulationScope,
    otherVessel
  );

  @BeforeEach
  void giveTheVesselsTheirComponents() {
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void returnedValueIsStable() {
    final Reporter<Object, Object, Integer> value = factory.get(scopeA);
    assertThat(value.apply(null, null)).isEqualTo(1);
    assertThat(value.apply(null, null)).isEqualTo(1);
    assertThat(value.apply(null, null)).isEqualTo(1);
  }

  @Test
  void delegateCalledOnlyOncePerVessel() {
    factory.get(scopeA);
    factory.get(AgentScope.of(simulationScope, vessel));
    assertThat(counter).hasValue(1);
  }

  @Test
  void eachVesselAsksTheValueOnceForItself() {
    assertThat(factory.get(scopeA).apply(null, null)).isEqualTo(1);
    assertThat(factory.get(scopeB).apply(null, null)).isEqualTo(2);
  }

  @Test
  void returnsConstant() {
    assertThat(factory.get(scopeA))
      .isInstanceOf(Constant.class)
      .extracting(value -> value.apply(null, null))
      .isEqualTo(1);
  }

  /** A value counting how many times it is asked. */
  private static final class CountingFactory
    extends GlobalLevelFactory<Reporter<Object, Object, Integer>>
    implements ReporterFactory<Scope, Object, Object, Integer>
  {

    private final transient AtomicInteger counter;

    CountingFactory(final AtomicInteger counter) {
      this.counter = counter;
    }

    @Override
    protected Reporter<Object, Object, Integer> newInstance(final Scope scope) {
      return (context, _) -> counter.incrementAndGet();
    }
  }
}
