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
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.fishing.tasks.landings.Factories.landCatches;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.fleet;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.market.MarketGrid;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;

/**
 * A vessel component a consumer uses but the vessel specification does not
 * list is a wiring error, caught before a simulation of the scenario starts.
 */
class VesselComponentWiringTest {

  @Test
  void aBehaviourBuildsTheComponentsItUsesWithoutListingThem() {
    final var hold = new AtomicReference<Hold>();
    final var portGrid = SpecificationFixtures.portGridWithTheHomePort();
    final var specification = vesselSpecification(
      fleet(globally(mock(VesselField.class)), globally(portGrid)),
      landCatches(
        vesselComponentFactory(_ -> {
          final Hold vesselHold = mock(Hold.class);
          hold.set(vesselHold);
          return vesselHold;
        }),
        constant(globally(Duration.ZERO)),
        globally(mock(MarketGrid.class))
      )
    );
    final var simulation = Scenario.builder()
      .startingDateTime(dateTime(LocalDateTime.of(2001, 1, 1, 0, 0)))
      .component("specification", specification)
      .build()
      .startNewSimulation();
    try {
      simulation
        .getComponent(VesselSpecification.class)
        .create(
          "vessel",
          Optional.of(SpecificationFixtures.HOME_PORT_CODE),
          Map.of()
        );

      assertThat(hold.get()).isNotNull();
    } finally {
      simulation.finish();
    }
  }
}
