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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.behaviour;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselComponent;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.HOME_PORT_CODE;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.newVessel;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.portGridWithTheHomePort;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.badlogic.gdx.ai.btree.leaf.Success;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.fields.VesselField;

/**
 * A vessel keeps each of its components, with a store of its own; a component
 * the vessel was not created with is a wiring error, not an absence. A
 * component is also a reporter of the vessel it is read for.
 */
class VesselComponentTest {

  private static final LocalDateTime CREATION = LocalDateTime.of(
    2026,
    1,
    1,
    0,
    0
  );

  private final VesselComponent<Object> component = vesselComponent(
    new NewObjectFactory()
  );

  /** @return a vessel created with {@code components}, all built */
  private static Vessel vesselWith(final VesselComponent<?>... components) {
    final Vessel vessel = newVessel(
      mock(TemporalSchedule.class),
      mock(VesselField.class),
      portGridWithTheHomePort(),
      behaviour(vesselComponentFactory(scope -> new Success<>())),
      components
    );
    vessel.setStartingState(Optional.of(HOME_PORT_CODE), Map.of(), CREATION);
    vessel.buildComponents();
    return vessel;
  }

  @Test
  void theVesselHasTheComponentItsFactoryBuilt() {
    final Vessel vessel = vesselWith(component);

    assertThat(component.of(vessel)).isInstanceOf(Object.class);
    assertThat(component.findIn(vessel)).containsSame(component.of(vessel));
  }

  @Test
  void asAVesselValueAComponentGivesTheComponentOfTheVesselItIsReadFor() {
    final Vessel vessel = vesselWith(component);
    final Vessel otherVessel = vesselWith(component);

    final Reporter<Vessel, Object, Object> value = component.get(GLOBAL_SCOPE);

    assertThat(value.apply(vessel, null)).isSameAs(component.of(vessel));
    assertThat(value.apply(otherVessel, null)).isSameAs(
      component.of(otherVessel)
    );
  }

  @Test
  void asAVesselValueAComponentTheVesselLacksIsAWiringError() {
    final Vessel vessel = vesselWith();

    assertThatThrownBy(() -> component.get(GLOBAL_SCOPE).apply(vessel, null))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("Vessel vessel");
  }

  @Test
  void twoEqualComponentsAreTwoKeysAndGiveTwoComponents() {
    final NewObjectFactory factory = new NewObjectFactory();
    final VesselComponent<Object> first = vesselComponent(factory);
    final VesselComponent<Object> second = vesselComponent(factory);
    final Vessel vessel = vesselWith(first, second);

    assertThat(first).isNotEqualTo(second);
    assertThat(first.of(vessel)).isNotSameAs(second.of(vessel));
  }

  @Test
  void aComponentTheVesselWasNotCreatedWithIsAWiringError() {
    final Vessel vessel = vesselWith();

    assertThatThrownBy(() -> component.of(vessel))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("Vessel vessel");
    assertThatThrownBy(() -> component.findIn(vessel)).isInstanceOf(
      IllegalStateException.class
    );
  }

  private static final class NewObjectFactory
    extends VesselComponentScopeFactory<Object>
  {

    @Override
    protected Object newInstance(final VesselComponentScope scope) {
      return new Object();
    }
  }
}
