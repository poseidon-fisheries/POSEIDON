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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import com.google.common.collect.ImmutableList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.engine.SimState;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.positions.Positions;

final class CreateVesselsAtPortTest {

  private static final Cell PORT_CELL = new Cell(1, 2);

  private final VesselSpecification specification = mock(
    VesselSpecification.class
  );
  private final Fleet fleet = mock(Fleet.class);
  private final Port port = testPort("P1", PORT_CELL.getPoint());
  private final Ports ports = new Ports(List.of(port));
  private final AtomicInteger counter = new AtomicInteger();
  private final Simulation simulation = mock(Simulation.class);

  @BeforeEach
  void setUp() {
    when(specification.getFleet()).thenReturn(fleet);
    when(fleet.getPorts()).thenReturn(ports);
  }

  private CreateVesselsAtPort creating(final int numberOfVessels) {
    return new CreateVesselsAtPort(
      specification,
      p -> p.getCode() + "-" + counter.incrementAndGet(),
      port,
      numberOfVessels
    );
  }

  @Test
  void createsTheGivenNumberOfVesselsWithNewIdsAndThePortAsHome() {
    creating(2).step(mock(SimState.class));

    verify(specification).create("P1-1", Optional.of("P1"), Map.of());
    verify(specification).create("P1-2", Optional.of("P1"), Map.of());
    verify(specification, times(2)).create(any(), any(), anyMap());
  }

  @Test
  void createdVesselsAreDockedAtTheirHomePortWithNoAttributes() {
    final ModelGrid modelGrid = ModelGrid.create(
      3,
      3,
      new Envelope(0, 3, 0, 3)
    );
    final TemporalSchedule schedule = new TemporalSchedule(
      LocalDateTime.of(2001, 1, 1, 0, 0)
    );
    final Positions<Vessel> positions = new Positions<>(schedule, modelGrid);
    final Fleet fleet = new Fleet(
      schedule,
      new SimpleEventManager(),
      positions,
      ports
    );
    final VesselSpecification specification = new VesselSpecification(
      SimulationScope.of(simulation),
      fleet,
      schedule,
      vesselComponentFactory(_ -> mock(VesselTask.class)),
      ImmutableList.of()
    );

    new CreateVesselsAtPort(
      specification,
      p -> p.getCode() + "-" + counter.incrementAndGet(),
      port,
      2
    ).step(mock(SimState.class));

    assertThat(fleet.getVessels()).hasSize(2);
    for (final Vessel vessel : fleet.getVessels()) {
      assertThat(vessel.getHomePort()).containsSame(port);
      assertThat(vessel.isDockedAt(port)).isTrue();
      assertThat(vessel.getAttributes()).isEmpty();
      assertThat(positions.positionOf(vessel)).isEqualTo(
        modelGrid.toPoint(PORT_CELL)
      );
    }
  }

  @Test
  void createsNoVesselsWhenTheNumberIsZero() {
    creating(0).step(mock(SimState.class));

    verify(specification, never()).create(any(), any(), anyMap());
  }

  @Test
  void rejectsAPortItsGridDoesNotHold() {
    when(fleet.getPorts()).thenReturn(new Ports(List.of()));

    assertThatThrownBy(() -> creating(1))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("P1");
  }

  @Test
  void rejectsAPortOfAnotherGridWithTheSameCode() {
    final Port otherPort = testPort(port.getCode(), new Cell(2, 1).getPoint());
    when(fleet.getPorts()).thenReturn(new Ports(List.of(otherPort)));

    assertThatThrownBy(() -> creating(1)).isInstanceOf(
      IllegalArgumentException.class
    );
  }
}
