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
import static uk.ac.ox.poseidon.fishing.social.Factories.sharedFishingActionListener;
import static uk.ac.ox.poseidon.fishing.social.Factories.socialNetwork;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.AbstractListener;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class SharedEventListenerFactoryTest {

  private final Simulation simulation = simulation();
  private final Vessel a = mock(Vessel.class);
  private final Vessel b = mock(Vessel.class);
  private final Fleet fleet = fleetOf(a, b);
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );
  private final AgentScope<Vessel> scopeB = AgentScope.of(simulationScope, b);
  private final SocialNetworkFactory network = socialNetwork(globally(fleet));
  private final EventSharerFactory<FishingActionEvent> fishingActionSharer =
    fishingActionSharer(network);
  private final RecordingListenerFactory listener =
    new RecordingListenerFactory();
  private final SharedEventListenerFactory<
    FishingActionEvent,
    RecordingListener
  > factory = sharedFishingActionListener(listener, fishingActionSharer);

  /** @return a mocked fleet of {@code vessels}, in that order */
  private static Fleet fleetOf(final Vessel... vessels) {
    final Fleet fleet = mock(Fleet.class);
    when(fleet.getVessels()).thenReturn(ImmutableSet.copyOf(vessels));
    return fleet;
  }

  @BeforeEach
  void giveTheMocksComponentsAndPresence() {
    when(a.getFactoryComponents()).thenReturn(new Components());
    when(b.getFactoryComponents()).thenReturn(new Components());
    when(a.isPresent()).thenReturn(true);
    when(b.isPresent()).thenReturn(true);
  }

  private static Simulation simulation() {
    final Simulation simulation = mock(Simulation.class);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getEventManager()).thenReturn(new SimpleEventManager());
    return simulation;
  }

  private static class RecordingListener
    extends AbstractListener<FishingActionEvent>
  {

    private final List<FishingActionEvent> heard = new ArrayList<>();

    RecordingListener() {
      super(FishingActionEvent.class);
    }

    @Override
    public void receive(final FishingActionEvent event) {
      heard.add(event);
    }
  }

  private static final class RecordingListenerFactory
    extends AgentLevelFactory<Vessel, RecordingListener>
  {

    @Override
    protected RecordingListener newInstance(final AgentScope<Vessel> scope) {
      return new RecordingListener();
    }
  }

  private static FishingActionEvent fishingEventBy(final Vessel vessel) {
    final ExtendedFishingAction action = mock(ExtendedFishingAction.class);
    when(action.getAgent()).thenReturn(vessel);
    return new FishingActionEvent(action, null);
  }

  @Test
  void aFishingEventByOneOfTheVesselsSourcesReachesItsListener() {
    resolve(factory, scopeB).get();
    resolve(network, simulationScope).get().addTie(a, b);
    final FishingActionEvent fishingEventByA = fishingEventBy(a);

    resolve(fishingActionSharer, simulationScope)
      .get()
      .receive(fishingEventByA);

    assertThat(resolve(listener, scopeB).get().heard).containsExactly(
      fishingEventByA
    );
  }

  @Test
  void theListenerHearsNothingOnceTheVesselComponentsEnd() {
    final RecordingListener listenerOfB = resolve(factory, scopeB).get();
    resolve(network, simulationScope).get().addTie(a, b);
    b.getFactoryComponents().end();

    resolve(fishingActionSharer, simulationScope)
      .get()
      .receive(fishingEventBy(a));

    assertThat(listenerOfB.heard).isEmpty();
  }

  @Test
  void givesTheListenerTheListenersFactoryGivesForTheVessel() {
    assertThat(resolve(factory, scopeB).get())
      .isNotNull()
      .isSameAs(resolve(listener, scopeB).get());
  }

  @Test
  void buildingItTwiceForAVesselRegistersOnce() {
    resolve(factory, scopeB).get();
    resolve(factory, scopeB).get();
    resolve(network, simulationScope).get().addTie(a, b);

    resolve(fishingActionSharer, simulationScope)
      .get()
      .receive(fishingEventBy(a));

    assertThat(resolve(listener, scopeB).get().heard).hasSize(1);
  }
}
