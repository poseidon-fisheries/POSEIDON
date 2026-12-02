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

package uk.ac.ox.poseidon.core.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.events.Factories.eventClearer;
import static uk.ac.ox.poseidon.core.events.Factories.eventPublisher;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

class FactoriesTest {

  private final Simulation simulation = mock(Simulation.class);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);

  @BeforeEach
  void giveTheSimulationItsFactoryComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void eventPublisherResolvesToTheSimulationsEventManager() {
    final EventManager eventManager = mock(EventManager.class);
    when(simulation.getEventManager()).thenReturn(eventManager);

    final EventPublisher publisher = resolve(eventPublisher(), scope).get();

    assertThat(publisher).isSameAs(eventManager);
  }

  @Test
  void anEventManagerIsAnEventPublisher() {
    assertThat(EventManager.class).isAssignableTo(EventPublisher.class);
  }

  @Test
  void eventClearerClearsTheResolvedAccumulator() {
    final EventAccumulator<String> accumulator = new EventAccumulator<>(
      String.class
    );
    accumulator.receive("a");
    final EventClearerFactory<SimulationScope<?>> factory = eventClearer(
      globally(accumulator)
    );

    resolve(factory, scope).get().step(simulation);

    assertThat(accumulator.getEvents()).isEmpty();
  }

  @Test
  void aListenerFactoryRegistersItsListenerWhenBuilt() {
    final EventManager eventManager = mock(EventManager.class);
    when(simulation.getEventManager()).thenReturn(eventManager);

    final SimpleListener<String> listener = resolve(
      new StringListenerFactory(),
      scope
    ).get();

    verify(eventManager).addListener(listener);
  }

  private static final class StringListenerFactory
    extends SimulationEventListenerFactory<SimpleListener<String>>
  {

    @Override
    protected SimpleListener<String> newListener(
      final SimulationScope<Void> scope
    ) {
      return new SimpleListener<>(String.class, _ -> {});
    }
  }
}
