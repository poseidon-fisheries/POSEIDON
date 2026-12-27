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
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.makeFishingTrip;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.makeTrip;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;

import com.badlogic.gdx.ai.btree.BranchTask;
import com.badlogic.gdx.ai.btree.Task;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.geography.grids.Cell;

final class MakeTripFactoryTest {

  // Kept in fields: a scope holds its vessel weakly
  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);
  private final AgentScope<Vessel> scope = scope();

  @SuppressWarnings("unchecked")
  private final Task<Vessel> child = mock(Task.class);

  private AgentScope<Vessel> scope() {
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getTemporalSchedule()).thenReturn(
      mock(TemporalSchedule.class)
    );
    return AgentScope.of(SimulationScope.of(simulation), vessel);
  }

  @Test
  void buildsATripBlockWithItsChildren() {
    final MakeTripFactory factory = makeTrip(
      globalReporter((_, _) -> new Cell(1, 2)),
      globalReporter((_, _) -> Money.of(CurrencyUnit.EUR, 1.0)),
      vesselComponentFactory(_ -> child)
    );

    final BranchTask<Vessel> tripBlock = resolve(factory, scope).get();

    assertThat(tripBlock).isInstanceOf(TripBlock.class);
    assertThat(tripBlock.getChildCount()).isEqualTo(1);
    assertThat(tripBlock.getChild(0)).isSameAs(child);
  }

  @Test
  void buildsAFishingTripBlockWithItsChildren() {
    final MakeFishingTripFactory factory = makeFishingTrip(
      globalReporter((_, _) -> new Cell(1, 2)),
      vesselComponentFactory(_ -> child)
    );

    final BranchTask<Vessel> tripBlock = resolve(factory, scope).get();

    assertThat(tripBlock).isInstanceOf(TripBlock.class);
    assertThat(tripBlock.getChildCount()).isEqualTo(1);
  }
}
