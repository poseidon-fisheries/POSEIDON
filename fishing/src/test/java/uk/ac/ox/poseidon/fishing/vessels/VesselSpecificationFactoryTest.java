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

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.utils.Factories.object;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.scenarioHolding;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class VesselSpecificationFactoryTest {

  private final Factory<? super SimulationScope<?>, Fleet> fleet = globally(
    null
  );
  private final Factory<? super AgentScope<Vessel>, ?> holdComponent = object(
    "hold"
  );
  private final Factory<? super AgentScope<Vessel>, ?> gearComponent = object(
    "gear"
  );

  @SuppressWarnings("unchecked")
  private <T> Factory<SimulationScope<?>, T> literalStandIn(
    final Object literal
  ) {
    return (Factory<SimulationScope<?>, T>) (Factory<?, ?>) object(literal);
  }

  @Test
  void keepsListingOrder() {
    final var specification = vesselSpecification(
      fleet,
      vesselComponentFactory(_ -> null),
      holdComponent,
      gearComponent
    );

    assertThat(specification.getAdditionalComponents()).containsExactly(
      holdComponent,
      gearComponent
    );
  }

  @Test
  void keepsListingOrderAfterYamlRoundTrip() {
    // Stand-ins that YAML can hold: a literal where a fleet and a behaviour go
    final var scenario = Scenario.builder()
      .component(
        "vesselSpecification",
        vesselSpecification(
          this.<Fleet>literalStandIn("fleet"),
          literalStandIn("behaviour"),
          holdComponent,
          gearComponent
        )
      )
      .build();

    final var loaded = new ScenarioLoader().load(
      new ScenarioWriter().write(scenario)
    );

    final var specification = (VesselSpecificationFactory) loaded
      .getComponents()
      .get("vesselSpecification");
    assertThat(specification.getAdditionalComponents()).containsExactly(
      holdComponent,
      gearComponent
    );
  }

  @Test
  void keepsAnAdditionalComponentSelectorAfterYamlRoundTrip() {
    final var gear = selectedBy(
      "main_fishing_gear",
      entry("PS", object("seine")),
      entry("OTB", object("trawl"))
    );
    final var scenario = scenarioHolding(holdComponent, gear);
    final var writer = new ScenarioWriter();

    final String yaml = writer.write(scenario);
    final Scenario loaded = new ScenarioLoader().load(yaml);

    assertThat(writer.write(loaded))
      .isEqualTo(yaml)
      .contains("main_fishing_gear", "seine", "trawl");
  }
}
