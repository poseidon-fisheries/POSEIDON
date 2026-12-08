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
import static uk.ac.ox.poseidon.fishing.social.Factories.socialNetwork;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.badlogic.gdx.ai.btree.leaf.Success;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

class SocialNetworkFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Simulation otherSimulation = mock(Simulation.class);
  private final TemporalSchedule schedule = mock(TemporalSchedule.class);
  private final Fleet fleet = new Fleet(
    schedule,
    mock(EventManager.class),
    mock(VesselField.class),
    mock(PortGrid.class)
  );
  private final SocialNetworkFactory factory = socialNetwork(globally(fleet));

  @BeforeEach
  void giveTheMocksComponents() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getTemporalSchedule()).thenReturn(schedule);
    when(otherSimulation.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void givesOneNetworkPerSimulation() {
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
  void vesselsAddedToTheFleetLaterAreCandidates() {
    final SocialNetwork network = resolve(
      factory,
      SimulationScope.of(simulation)
    ).get();

    final Vessel vessel = resolve(
      vesselSpecification(
        globally(fleet),
        vesselComponentFactory(scope -> new Success<>())
      ),
      SimulationScope.of(simulation)
    )
      .get()
      .create("A", Optional.empty(), Map.of());

    assertThat(network.getCandidates()).containsExactly(vessel);
  }
}
