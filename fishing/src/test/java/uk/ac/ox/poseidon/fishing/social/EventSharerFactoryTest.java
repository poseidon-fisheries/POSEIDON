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

package uk.ac.ox.poseidon.fishing.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.social.Factories.fishingActionSharer;
import static uk.ac.ox.poseidon.fishing.social.Factories.socialNetwork;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.ForwardingEventManager;
import uk.ac.ox.poseidon.core.events.Listener;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class EventSharerFactoryTest {

  private final EventManager simulationEventManager = new SimpleEventManager();
  private final Simulation simulation = simulation(simulationEventManager);
  private final Simulation otherSimulation = simulation(
    new SimpleEventManager()
  );
  private final Vessel a = vessel(simulationEventManager);
  private final Vessel b = vessel(simulationEventManager);
  private final Fleet fleet = fleetOf(a, b);
  private final SocialNetworkFactory network = socialNetwork(globally(fleet));
  private final EventSharerFactory<FishingActionEvent> factory =
    fishingActionSharer(network);

  private static Simulation simulation(final EventManager eventManager) {
    final Simulation simulation = mock(Simulation.class);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getEventManager()).thenReturn(eventManager);
    return simulation;
  }

  private static Vessel vessel(final EventManager simulationEventManager) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.isPresent()).thenReturn(true);
    when(vessel.getEventManager()).thenReturn(
      new ForwardingEventManager(simulationEventManager)
    );
    return vessel;
  }

  /** @return a mocked fleet of {@code vessels}, in that order */
  private static Fleet fleetOf(final Vessel... vessels) {
    final Fleet fleet = mock(Fleet.class);
    when(fleet.getVessels()).thenReturn(ImmutableSet.copyOf(vessels));
    return fleet;
  }

  @Test
  void givesOneSharerPerSimulation() {
    final SimulationScope<Void> scope = SimulationScope.of(simulation);
    final SimulationScope<Void> otherScope = SimulationScope.of(
      otherSimulation
    );

    assertThat(resolve(factory, scope).get())
      .isNotNull()
      .isSameAs(resolve(factory, scope).get());
    assertThat(resolve(factory, scope).get()).isNotSameAs(
      resolve(factory, otherScope).get()
    );
  }

  @Test
  void aFishingEventBroadcastOnAVesselsEventManagerReachesItsRecipientThroughForwarding() {
    final SimulationScope<Void> scope = SimulationScope.of(simulation);
    final List<FishingActionEvent> heardByB = new ArrayList<>();
    resolve(factory, scope).get().register(
      b,
      new Listener<FishingActionEvent>() {
        @Override
        public Class<FishingActionEvent> getEventClass() {
          return FishingActionEvent.class;
        }

        @Override
        public void receive(final FishingActionEvent event) {
          heardByB.add(event);
        }
      }
    );
    resolve(network, scope).get().addTie(a, b);
    final ExtendedFishingAction action = mock(ExtendedFishingAction.class);
    when(action.getAgent()).thenReturn(a);
    final FishingActionEvent fishingEventByA = new FishingActionEvent(
      action,
      null
    );

    a.getEventManager().broadcast(fishingEventByA);

    assertThat(heardByB).containsExactly(fishingEventByA);
  }
}
