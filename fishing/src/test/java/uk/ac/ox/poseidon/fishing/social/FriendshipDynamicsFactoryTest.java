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
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.social.Factories.friendshipDynamics;
import static uk.ac.ox.poseidon.fishing.social.Factories.socialNetwork;

import com.google.common.collect.ImmutableSet;
import ec.util.MersenneTwisterFast;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.ForwardingEventManager;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class FriendshipDynamicsFactoryTest {

  private final EventManager simulationEventManager = new SimpleEventManager();
  private final Simulation simulation = simulation(simulationEventManager);
  private final Simulation otherSimulation = simulation(
    new SimpleEventManager()
  );
  private final Vessel a = vessel(simulationEventManager);
  private final Vessel b = vessel(simulationEventManager);
  private final Fleet fleet = fleetOf(a, b);
  private final SocialNetworkFactory network = socialNetwork(globally(fleet));
  private final FriendshipDynamicsFactory factory = friendshipDynamics(
    network,
    1,
    constant(true)
  );

  private static Simulation simulation(final EventManager eventManager) {
    final Simulation simulation = mock(Simulation.class);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    simulation.random = new MersenneTwisterFast(0);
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

  private static void startTrip(final Vessel vessel) {
    vessel
      .getEventManager()
      .broadcast(
        new FishingTripStartEvent(vessel, mock(Port.class), LocalDateTime.MIN)
      );
  }

  @Test
  void givesOneDynamicsPerSimulation() {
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
  void aTripStartBroadcastOnAVesselsEventManagerRecruitsItsFriendsThroughForwarding() {
    final SimulationScope<Void> scope = SimulationScope.of(simulation);
    resolve(factory, scope).get();

    startTrip(a);

    assertThat(resolve(network, scope).get().getSources(a)).containsExactly(b);
    assertThat(resolve(network, scope).get().getRecipients(a)).isEmpty();
  }

  @Test
  void aTargetGivenAsAValueOfTheVesselIsUsed() {
    final SimulationScope<Void> scope = SimulationScope.of(simulation);
    resolve(
      friendshipDynamics(network, constant(0), constant(true)),
      scope
    ).get();

    startTrip(a);

    assertThat(resolve(network, scope).get().getSources(a)).isEmpty();
  }
}
