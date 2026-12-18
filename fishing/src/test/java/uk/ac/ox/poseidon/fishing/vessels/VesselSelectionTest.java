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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.core.utils.Factories.object;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.fleet;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.HOME_PORT_CODE;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.portGridWithTheHomePort;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.resolving;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.scenarioHolding;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.componentProperty;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSelector;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.utils.ObjectFactory;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.AttributeUpdate;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.reporters.ComponentPropertyFactory;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

/**
 * A selector follows its attribute and preserves the selected component
 * across changes to that attribute.
 */
class VesselSelectionTest {

  private final Factory<? super AgentScope<Vessel>, Object> ps =
    vesselComponentFactory(_ -> "PS");
  private final Factory<? super AgentScope<Vessel>, Object> other =
    vesselComponentFactory(_ -> "other");

  /** A behaviour that runs for a day, so that a present vessel can step. */
  private static final class WaitingADay extends VesselTask {

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING
        ? Status.SUCCEEDED
        : runFor(Duration.ofDays(1));
    }
  }

  private static <T> Optional<T> componentInSimulation(
    final ComponentSource<? super AgentScope<Vessel>, ? extends T> component,
    final Map<String, Object> attributes
  ) {
    final var fleet = fleet(
      globally(mock(VesselField.class)),
      globally(portGridWithTheHomePort())
    );
    final var specification = vesselSpecification(
      fleet,
      vesselComponentFactory(scope -> new WaitingADay()),
      resolving(component)
    );
    final var simulation = Scenario.builder()
      .startingDateTime(dateTime(LocalDateTime.of(2001, 1, 1, 0, 0)))
      .component("fleet", fleet)
      .component("specification", specification)
      .build()
      .startNewSimulation();
    final Optional<T> product;
    try {
      final Vessel vessel = simulation
        .getComponent(VesselSpecification.class)
        .create("V1", Optional.of(HOME_PORT_CODE), attributes);
      simulation.schedule.step(simulation);
      product = Optional.of(
        resolve(
          component,
          AgentScope.of(SimulationScope.of(simulation), vessel)
        ).get()
      );
    } finally {
      simulation.finish();
    }
    return product;
  }

  @Test
  void listedValuesGiveTheirFactoriesComponents() {
    final var component = selectedBy(
      "gear",
      entry("PS", ps),
      entry("OTB", other)
    );

    assertThat(componentInSimulation(component, Map.of("gear", "PS"))).contains(
      "PS"
    );
    assertThat(
      componentInSimulation(component, Map.of("gear", "OTB"))
    ).contains("other");
  }

  @Test
  void anUnlistedValueOfAPresentVesselFailsNamingTheVesselAttributeAndValue() {
    final ComponentSelector<Vessel, Object> chosen = selectedBy(
      "gear",
      entry("PS", ps)
    );

    assertThatThrownBy(() ->
      componentInSimulation(chosen, Map.of("gear", "OTB"))
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("gear")
      .hasMessageContaining("OTB");
  }

  @Test
  void aMissingAttributeIsAnError() {
    final ComponentSelector<Vessel, Object> chosen = selectedBy(
      "gear",
      entry("PS", ps)
    );

    assertThatThrownBy(() -> componentInSimulation(chosen, Map.of()))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("gear")
      .hasMessageContaining("null");
  }

  @Test
  void aNonStringValueIsAnError() {
    final var component = selectedBy("gear", entry("1", ps));

    assertThatThrownBy(() ->
      componentInSimulation(component, Map.of("gear", 1L))
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("gear")
      .hasMessageContaining("1");
  }

  @Test
  void withNoListedValuesEveryValueIsRejected() {
    final ComponentSelector<Vessel, Object> component = selectedBy("gear");

    assertThatThrownBy(() ->
      componentInSimulation(component, Map.of("gear", "PS"))
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("gear")
      .hasMessageContaining("PS");
    assertThatThrownBy(() ->
      componentInSimulation(component, Map.of("gear", 1L))
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("1");
  }

  @Test
  void withNoListedValuesTheAttributeIsStillRequired() {
    final ComponentSelector<Vessel, Object> component = selectedBy("gear");

    assertThatThrownBy(() -> componentInSimulation(component, Map.of()))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("V1")
      .hasMessageContaining("gear")
      .hasMessageContaining("null");
  }

  @Test
  void duplicateKeysAreAnError() {
    assertThatThrownBy(() ->
      selectedBy("gear", entry("PS", ps), entry("PS", other))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("PS");
  }

  @Test
  void survivesAYamlRoundTripKeepingValuesAndOrder() {
    final ComponentSelector<Vessel, Object> chosen = selectedBy(
      "gear",
      entry("PS", object("ps")),
      entry("GNS", object("gns")),
      entry("OTB", object("otb"))
    );

    final String written = write(chosen);
    final ComponentSelector<Vessel, ?> loaded = roundTrip(chosen);

    assertThat(written)
      .doesNotContain("Variant")
      .doesNotContain("NoComponent")
      .doesNotContain("unlistedValueHandling")
      .containsPattern(
        "PS: !!uk\\.ac\\.ox\\.poseidon\\.core\\.utils\\.ObjectFactory"
      );
    assertThat(loaded.getAttribute()).isEqualTo("gear");
    assertThat(loaded.getEntries().keySet()).containsExactly(
      "PS",
      "GNS",
      "OTB"
    );
    assertThat(
      componentInSimulation(loaded, Map.of("gear", "PS"))
    ).hasValueSatisfying(value -> assertThat(value).isEqualTo("ps"));
    assertThat(
      componentInSimulation(loaded, Map.of("gear", "OTB"))
    ).hasValueSatisfying(value -> assertThat(value).isEqualTo("otb"));
  }

  @Test
  void factoriesOfTwoGearClassesGiveAComponentOfAGear() {
    final Factory<? super AgentScope<Vessel>, SeineGear> seine =
      vesselComponentFactory(_ -> new SeineGear());
    final Factory<? super AgentScope<Vessel>, TrawlGear> trawl =
      vesselComponentFactory(_ -> new TrawlGear());

    final var gear = takesAGear(
      selectedBy("gear", entry("PS", seine), entry("OTB", trawl))
    );

    assertThat(gear.getEntries()).hasSize(2);
  }

  @Test
  void returningToTrawlKeepsTheGearAndItsState() {
    final var trawl = vesselComponentFactory(_ -> new TrawlGear());
    final var directTrawl = trawl;
    final ComponentSelector<Vessel, TestGear> gear = selectedBy(
      "gear",
      entry("OTB", trawl),
      entry("PS", vesselComponentFactory(_ -> new SeineGear()))
    );
    final var specification = vesselSpecification(
      fleet(
        globally(mock(VesselField.class)),
        globally(portGridWithTheHomePort())
      ),
      vesselComponentFactory(_ -> new WaitingADay()),
      directTrawl,
      resolving(gear)
    );
    final var simulation = Scenario.builder()
      .startingDateTime(dateTime(LocalDateTime.of(2001, 1, 1, 0, 0)))
      .component("specification", specification)
      .build()
      .startNewSimulation();
    try {
      final Vessel vessel = simulation
        .getComponent(VesselSpecification.class)
        .create("V1", Optional.of(HOME_PORT_CODE), Map.of("gear", "OTB"));
      final var scope = AgentScope.of(SimulationScope.of(simulation), vessel);
      final var selection = resolve(gear, scope);
      final TestGear trawlGear = selection.get();
      trawlGear.fish(mock(Fisheable.class));
      simulation.schedule.step(simulation);

      vessel.queue(
        new AttributeUpdate(ImmutableMap.of("gear", "PS"), ImmutableSet.of())
      );
      simulation.schedule.step(simulation);
      assertThat(selection.get()).isInstanceOf(SeineGear.class);

      vessel.queue(
        new AttributeUpdate(ImmutableMap.of("gear", "OTB"), ImmutableSet.of())
      );
      simulation.schedule.step(simulation);

      assertThat(selection.get())
        .isSameAs(trawlGear)
        .isSameAs(resolve(directTrawl, scope).get());
      assertThat(selection.get().operations).isEqualTo(1);
    } finally {
      simulation.finish();
    }
  }

  private static ComponentSelector<Vessel, ? extends Gear> takesAGear(
    final ComponentSelector<Vessel, ? extends Gear> gear
  ) {
    return gear;
  }

  @Test
  void aCalibrationAddressIntoTheEntriesReplacesTheSharedSelector() {
    final var gear = selectedBy(
      "gear",
      entry("PS", object(1.0)),
      entry("OTB", object(2.0))
    );
    final Scenario scenario = scenarioHolding(
      componentProperty(gear, "size"),
      componentProperty(gear, "length")
    );

    final Scenario derived = scenario.with(
      "specification.additionalComponents[0].component.entries(OTB).value",
      5.0
    );

    final var components = derived
      .component("specification", VesselSpecificationFactory.class)
      .getAdditionalComponents();
    final Object source = (
      (ComponentPropertyFactory<?>) components.getFirst()
    ).getComponent();
    final var derivedGear = (ComponentSelector<?, ?>) source;
    assertThat(
      ((ComponentPropertyFactory<?>) components.getLast()).getComponent()
    ).isSameAs(derivedGear);
    assertThat(
      ((ObjectFactory<?>) derivedGear.getEntries().get("OTB")).getValue()
    ).isEqualTo(5.0);
    assertThat(
      ((ObjectFactory<?>) derivedGear.getEntries().get("PS")).getValue()
    ).isEqualTo(1.0);
  }

  @Test
  void duplicateKeysInYamlAreAnError() {
    final String yaml = write(
      selectedBy("gear", entry("PS", object(1)))
    ).replace(
      "PS: !!uk.ac.ox.poseidon.core.utils.ObjectFactory",
      "PS: !!uk.ac.ox.poseidon.core.utils.ObjectFactory {value: 2}\n          PS: !!uk.ac.ox.poseidon.core.utils.ObjectFactory"
    );

    assertThatThrownBy(() -> new ScenarioLoader().load(yaml))
      .isInstanceOf(org.yaml.snakeyaml.constructor.DuplicateKeyException.class)
      .hasMessageContaining("duplicate key PS");
  }

  private static String write(final ComponentSelector<Vessel, ?> component) {
    return new ScenarioWriter().write(
      scenarioHolding(componentProperty(component, "size"))
    );
  }

  @SuppressWarnings("unchecked")
  private static ComponentSelector<Vessel, ?> roundTrip(
    final ComponentSelector<Vessel, ?> component
  ) {
    final var specification = new ScenarioLoader()
      .load(write(component))
      .component("specification", VesselSpecificationFactory.class);
    final var reader = (ComponentPropertyFactory<?>) specification
      .getAdditionalComponents()
      .getFirst();
    final Object source = reader.getComponent();
    return (ComponentSelector<Vessel, ?>) source;
  }

  private abstract static class TestGear implements Gear {

    private int operations;

    @Override
    public Supplier<Duration> getFishingEventDurationSupplier() {
      return () -> Duration.ZERO;
    }

    @Override
    public Duration getExpectedFishingEventDuration() {
      return Duration.ZERO;
    }

    @Override
    public Bucket fish(final Fisheable fisheable) {
      operations++;
      return Bucket.empty();
    }
  }

  private static final class SeineGear extends TestGear {}

  private static final class TrawlGear extends TestGear {}
}
