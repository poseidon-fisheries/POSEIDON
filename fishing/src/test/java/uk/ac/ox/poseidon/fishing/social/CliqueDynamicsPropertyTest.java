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

import static dev.hegel.Generators.integers;
import static dev.hegel.Generators.longs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import dev.hegel.HegelTest;
import dev.hegel.Invariant;
import dev.hegel.Rule;
import dev.hegel.Stateful;
import dev.hegel.TestCase;
import ec.util.MersenneTwisterFast;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class CliqueDynamicsPropertyTest {

  private static final List<String> KEYS = List.of("X", "Y", "Z");
  private static final int MAXIMUM_FLEET_SIZE = 8;
  private static final int MAXIMUM_CLIQUE_SIZE_UPPER_BOUND = 5;
  private static final int MAXIMUM_STEPS = 60;

  static void startTrip(final CliqueDynamics dynamics, final Vessel vessel) {
    dynamics.receive(
      new FishingTripStartEvent(vessel, testPort("P1"), LocalDateTime.MIN)
    );
  }

  /**
   * Checks that every tie goes both ways, that no vessel is tied to itself or
   * has more than {@code maximumCliqueSize - 1} partners, and that every
   * vessel's partners are tied to each other: each partner's clique is the
   * vessel's.
   */
  static void assertCliqueInvariants(
    final SocialNetwork network,
    final List<Vessel> fleet,
    final int maximumCliqueSize
  ) {
    for (final Vessel vessel : fleet) {
      final Set<Vessel> partners = network.getRecipients(vessel);
      assertThat(network.getSources(vessel)).isEqualTo(partners);
      assertThat(partners)
        .doesNotContain(vessel)
        .hasSizeLessThan(maximumCliqueSize);
      final Set<Vessel> clique = cliqueOf(network, vessel);
      for (final Vessel partner : partners) {
        assertThat(cliqueOf(network, partner)).isEqualTo(clique);
      }
    }
  }

  private static Set<Vessel> cliqueOf(
    final SocialNetwork network,
    final Vessel vessel
  ) {
    final Set<Vessel> clique = new HashSet<>(network.getRecipients(vessel));
    clique.add(vessel);
    return clique;
  }

  @HegelTest(testCases = 300)
  void cliquesStayWholeTwoWayWithinTheirMaximumSizeAndEligibleAtTripStarts(
    final TestCase testCase
  ) {
    Stateful.run(
      new CliqueDynamicsStateMachine(testCase),
      testCase,
      MAXIMUM_STEPS
    );
  }

  private static final class CliqueDynamicsFixture {

    private final List<Vessel> fleet = new ArrayList<>();
    private final Map<Vessel, String> keys = new HashMap<>();
    private final Map<Vessel, Boolean> presence = new HashMap<>();
    private final SocialNetwork socialNetwork;
    private final CliqueDynamics cliqueDynamics;
    private final int maximumCliqueSize;

    CliqueDynamicsFixture(
      final int fleetSize,
      final int maximumCliqueSize,
      final long seed
    ) {
      this.maximumCliqueSize = maximumCliqueSize;
      for (int i = 0; i < fleetSize; i++) {
        final Vessel vessel = mock(Vessel.class);
        when(vessel.isPresent()).thenAnswer(_ -> presence.get(vessel));
        fleet.add(vessel);
        keys.put(vessel, KEYS.getFirst());
        presence.put(vessel, true);
      }
      socialNetwork = new SocialNetwork(() -> fleet);
      cliqueDynamics = new CliqueDynamics(
        socialNetwork,
        List.of((vessel, _) -> keys.get(vessel)),
        maximumCliqueSize,
        new MersenneTwisterFast(seed)
      );
    }

    void startTripAndAssertPartnersAreEligible(final int vesselIndex) {
      final Vessel vessel = fleet.get(vesselIndex);
      startTrip(cliqueDynamics, vessel);
      assertThat(socialNetwork.getRecipients(vessel)).allMatch(
        partner ->
          presence.get(vessel) &&
          presence.get(partner) &&
          keys.get(partner).equals(keys.get(vessel))
      );
    }

    void setGroupingKey(final int vesselIndex, final int keyIndex) {
      keys.put(fleet.get(vesselIndex), KEYS.get(keyIndex));
    }

    void togglePresence(final int vesselIndex) {
      final Vessel vessel = fleet.get(vesselIndex);
      presence.put(vessel, !presence.get(vessel));
    }

    void assertInvariants() {
      assertCliqueInvariants(socialNetwork, fleet, maximumCliqueSize);
    }
  }

  private static final class CliqueDynamicsStateMachine {

    private final CliqueDynamicsFixture cliqueDynamicsFixture;
    private final int fleetSize;

    CliqueDynamicsStateMachine(final TestCase testCase) {
      fleetSize = testCase.draw(
        integers().min(1).max(MAXIMUM_FLEET_SIZE),
        "fleetSize"
      );
      cliqueDynamicsFixture = new CliqueDynamicsFixture(
        fleetSize,
        testCase.draw(
          integers().min(1).max(MAXIMUM_CLIQUE_SIZE_UPPER_BOUND),
          "maximumCliqueSize"
        ),
        testCase.draw(longs(), "seed")
      );
    }

    private int drawVesselIndex(final TestCase testCase) {
      return testCase.draw(
        integers()
          .min(0)
          .max(fleetSize - 1),
        "vessel"
      );
    }

    @Rule
    void startTrip(final TestCase testCase) {
      cliqueDynamicsFixture.startTripAndAssertPartnersAreEligible(
        drawVesselIndex(testCase)
      );
    }

    @Rule
    void setGroupingKey(final TestCase testCase) {
      cliqueDynamicsFixture.setGroupingKey(
        drawVesselIndex(testCase),
        testCase.draw(
          integers()
            .min(0)
            .max(KEYS.size() - 1),
          "key"
        )
      );
    }

    @Rule
    void togglePresence(final TestCase testCase) {
      cliqueDynamicsFixture.togglePresence(drawVesselIndex(testCase));
    }

    @Invariant(alwaysRun = true)
    void assertCliqueInvariantsHold(final TestCase testCase) {
      cliqueDynamicsFixture.assertInvariants();
    }
  }
}
