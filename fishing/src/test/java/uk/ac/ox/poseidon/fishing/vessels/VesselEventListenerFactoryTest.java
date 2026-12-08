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
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselEventListener;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.AbstractListener;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;

class VesselEventListenerFactoryTest {

  // Kept in fields: a scope holds its vessel weakly
  private final Vessel vesselA = newVessel();
  private final Vessel vesselB = newVessel();
  private final AgentScope<Vessel> scopeA = scopeOf(vesselA);
  private final AgentScope<Vessel> scopeB = scopeOf(vesselB);
  private final CountingListenerFactory listener =
    new CountingListenerFactory();
  private final VesselEventListenerFactory<CountingListener> factory =
    vesselEventListener(listener);

  private static Vessel newVessel() {
    final EventManager eventManager = new SimpleEventManager();
    final Components components = new Components();
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(components);
    when(vessel.getEventManager()).thenReturn(eventManager);
    return vessel;
  }

  private static AgentScope<Vessel> scopeOf(final Vessel vessel) {
    return AgentScope.of(mock(SimulationScope.class), vessel);
  }

  private static class CountingListener extends AbstractListener<String> {

    private int count = 0;

    CountingListener() {
      super(String.class);
    }

    @Override
    public void receive(final String event) {
      count++;
    }
  }

  private static final class CountingListenerFactory
    extends AgentLevelFactory<Vessel, CountingListener>
  {

    @Override
    protected CountingListener newInstance(final AgentScope<Vessel> scope) {
      return new CountingListener();
    }
  }

  private static void broadcastOn(final Vessel vessel) {
    vessel.getEventManager().broadcast("event");
  }

  @Test
  void registersTheListenerOnTheVesselsEventManager() {
    resolve(factory, scopeA).get();
    broadcastOn(vesselA);

    assertThat(resolve(listener, scopeA).get().count).isEqualTo(1);
  }

  @Test
  void removesTheListenerWhenTheVesselComponentsEnd() {
    final CountingListener vesselListener = resolve(factory, scopeA).get();
    vesselA.getFactoryComponents().end();
    broadcastOn(vesselA);

    assertThat(vesselListener.count).isZero();
  }

  @Test
  void registersTheListenerOnlyOnceForAVessel() {
    resolve(factory, scopeA).get();
    resolve(factory, scopeA).get();
    broadcastOn(vesselA);

    assertThat(resolve(listener, scopeA).get().count).isEqualTo(1);
  }

  @Test
  void registersEachVesselsListenerOnItsOwnEventManager() {
    resolve(factory, scopeA).get();
    resolve(factory, scopeB).get();
    broadcastOn(vesselB);

    assertThat(resolve(listener, scopeA).get().count).isZero();
    assertThat(resolve(listener, scopeB).get().count).isEqualTo(1);
  }

  @Test
  void givesTheListenerTheListenersFactoryGivesForTheVessel() {
    assertThat(resolve(factory, scopeA).get())
      .isNotNull()
      .isSameAs(resolve(listener, scopeA).get());
  }
}
