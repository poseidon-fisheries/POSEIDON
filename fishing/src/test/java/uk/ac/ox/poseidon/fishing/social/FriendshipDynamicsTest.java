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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import ec.util.MersenneTwisterFast;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.fishing.trips.FishingTripEndEvent;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.trips.TripStartEvent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

class FriendshipDynamicsTest {

  private final Vessel self = presentVessel();
  private final List<Vessel> candidates = new ArrayList<>(List.of(self));
  private final SocialNetwork network = new SocialNetwork(() -> candidates);
  private final MersenneTwisterFast rng = new MersenneTwisterFast(42);

  private static Vessel presentVessel() {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.isPresent()).thenReturn(true);
    return vessel;
  }

  private List<Vessel> addCandidates(final int count) {
    final List<Vessel> added = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      added.add(presentVessel());
    }
    candidates.addAll(added);
    return added;
  }

  private FriendshipDynamics dynamics(
    final Reporter<? super Vessel, ? super Void, ? extends Number> target,
    final Reporter<? super Vessel, ? super Vessel, Boolean> condition
  ) {
    return new FriendshipDynamics(network, target, condition, rng);
  }

  private FriendshipDynamics dynamicsOfPresentFriends(final int target) {
    return dynamics(
      (vessel, _) -> target,
      (vessel, other) -> other.isPresent()
    );
  }

  private static FishingTripStartEvent fishingTripStartOf(final Vessel vessel) {
    return new FishingTripStartEvent(
      vessel,
      mock(Port.class),
      LocalDateTime.MIN
    );
  }

  private static void startTrip(
    final FriendshipDynamics dynamics,
    final Vessel vessel
  ) {
    dynamics.receive(fishingTripStartOf(vessel));
  }

  @Test
  void listensForFishingTripStarts() {
    assertThat(dynamicsOfPresentFriends(1).getEventClass()).isEqualTo(
      FishingTripStartEvent.class
    );
  }

  @Test
  void drawsTiesFromTheCandidatesToTheStartingVesselUpToTheTarget() {
    addCandidates(5);

    startTrip(dynamicsOfPresentFriends(3), self);

    assertThat(network.getSources(self)).hasSize(3).doesNotContain(self);
    assertThat(network.getRecipients(self)).isEmpty();
  }

  @Test
  void drawsEveryCandidateWhenThereAreFewerThanTheTarget() {
    final List<Vessel> others = addCandidates(2);

    startTrip(dynamicsOfPresentFriends(3), self);

    assertThat(network.getSources(self)).containsExactlyElementsOf(others);
  }

  @Test
  void drawsOnlyCandidatesTheConditionRelatesToTheVessel() {
    final Vessel sameGroup = presentVessel();
    final Vessel otherGroup = presentVessel();
    candidates.addAll(List.of(sameGroup, otherGroup));

    startTrip(
      dynamics(
        (vessel, _) -> 3,
        (vessel, other) ->
          (vessel == self && other == sameGroup) ||
          (vessel != self && other == otherGroup)
      ),
      self
    );

    assertThat(network.getSources(self)).containsExactly(sameGroup);
  }

  @Test
  void leavesTheTiesAloneBetweenTripStartsOfAVesselWithEnoughFriends() {
    addCandidates(5);
    final FriendshipDynamics dynamics = dynamicsOfPresentFriends(3);
    startTrip(dynamics, self);
    final var first = network.getSources(self);

    startTrip(dynamics, self);

    assertThat(network.getSources(self)).isEqualTo(first);
  }

  @Test
  void countsATieMadeElsewhereAsAFriend() {
    final Vessel friend = addCandidates(1).getFirst();
    addCandidates(3);
    network.addTie(friend, self);

    startTrip(dynamicsOfPresentFriends(2), self);

    assertThat(network.getSources(self)).hasSize(2).contains(friend);
  }

  @Test
  void dropsASourceFailingTheCondition() {
    final Vessel friend = addCandidates(1).getFirst();
    final FriendshipDynamics dynamics = dynamicsOfPresentFriends(1);
    startTrip(dynamics, self);
    when(friend.isPresent()).thenReturn(false);

    startTrip(dynamics, self);

    assertThat(network.getSources(self)).isEmpty();
  }

  @Test
  void replacesASourceFailingTheConditionWithANewTie() {
    final Vessel friend = addCandidates(1).getFirst();
    final FriendshipDynamics dynamics = dynamicsOfPresentFriends(1);
    startTrip(dynamics, self);
    when(friend.isPresent()).thenReturn(false);
    final Vessel newcomer = addCandidates(1).getFirst();

    startTrip(dynamics, self);

    assertThat(network.getSources(self)).containsExactly(newcomer);
  }

  @Test
  void keepsExcessEligibleSourcesWhenTheTargetFalls() {
    addCandidates(5);
    final int[] target = { 4 };
    final FriendshipDynamics dynamics = dynamics(
      (vessel, _) -> target[0],
      (vessel, other) -> other.isPresent()
    );
    startTrip(dynamics, self);
    final var four = network.getSources(self);

    target[0] = 1;
    startTrip(dynamics, self);

    assertThat(network.getSources(self)).isEqualTo(four);
  }

  @Test
  void recruitsAgainWhenTheTargetRisesAgain() {
    addCandidates(5);
    final int[] target = { 2 };
    final FriendshipDynamics dynamics = dynamics(
      (vessel, _) -> target[0],
      (vessel, other) -> other.isPresent()
    );
    startTrip(dynamics, self);

    target[0] = 4;
    startTrip(dynamics, self);

    assertThat(network.getSources(self)).hasSize(4);
  }

  @Test
  void readsTheTargetOnceForTheStartingVesselOnly() {
    addCandidates(5);
    final List<Vessel> asked = new ArrayList<>();
    final AtomicInteger reads = new AtomicInteger();

    startTrip(
      dynamics(
        (vessel, _) -> {
          asked.add(vessel);
          reads.incrementAndGet();
          return 2;
        },
        (vessel, other) -> other.isPresent()
      ),
      self
    );

    assertThat(reads).hasValue(1);
    assertThat(asked).containsExactly(self);
  }

  @Test
  void editsOnlyTheStartingVesselsIncomingTies() {
    final Vessel friend = addCandidates(1).getFirst();
    final Vessel other = addCandidates(1).getFirst();
    final Vessel another = addCandidates(1).getFirst();
    network.addTie(self, other);
    network.addTie(another, other);
    network.addTie(self, friend);

    startTrip(dynamicsOfPresentFriends(0), self);

    assertThat(network.getRecipients(self)).containsExactlyInAnyOrder(
      other,
      friend
    );
    assertThat(network.getSources(other)).containsExactlyInAnyOrder(
      self,
      another
    );
  }

  @Test
  void onlyAFishingTripStartTriggersRecruitment() {
    addCandidates(3);
    final SimpleEventManager eventManager = new SimpleEventManager();
    eventManager.addListener(dynamicsOfPresentFriends(2));
    eventManager.broadcast(
      new FishingTripEndEvent(
        self,
        LocalDateTime.MIN,
        ImmutableList.of(),
        ImmutableMap.of(),
        Duration.ofHours(1)
      )
    );
    assertThat(network.getSources(self)).isEmpty();

    eventManager.broadcast(fishingTripStartOf(self));
    assertThat(network.getSources(self)).hasSize(2);
  }

  @Test
  void aTripHomeTriggersNoRecruitment() {
    addCandidates(3);
    final SimpleEventManager eventManager = new SimpleEventManager();
    eventManager.addListener(dynamicsOfPresentFriends(2));
    eventManager.broadcast(
      new TripStartEvent(self, mock(Port.class), LocalDateTime.MIN)
    );

    assertThat(network.getSources(self)).isEmpty();
  }

  @Test
  void rejectsANegativeTarget() {
    addCandidates(1);

    assertThatThrownBy(() -> startTrip(dynamicsOfPresentFriends(-1), self))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("-1");
  }
}
