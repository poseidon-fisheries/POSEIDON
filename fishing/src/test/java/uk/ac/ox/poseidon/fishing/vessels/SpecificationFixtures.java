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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import java.util.Optional;
import java.util.function.Function;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

/**
 * Factories and specifications for tests that build vessels and their
 * components.
 */
public final class SpecificationFixtures {

  /** The code of the home port the vessels of tests are given. */
  static final String HOME_PORT_CODE = "P1";

  private SpecificationFixtures() {}

  /** Builds the given component once for each vessel. */
  public static <T> AgentLevelFactory<Vessel, T> vesselComponentFactory(
    final Function<AgentScope<Vessel>, T> build
  ) {
    return new AgentLevelFactory<>() {
      @Override
      protected T newInstance(final AgentScope<Vessel> scope) {
        return build.apply(scope);
      }
    };
  }

  /**
   * @return a mocked port grid with one port, of code {@link #HOME_PORT_CODE},
   *         on the cell (0, 0)
   */
  static PortGrid portGridWithTheHomePort() {
    final PortGrid portGrid = mock(PortGrid.class);
    final Port port = mock(Port.class);
    when(portGrid.getObject(HOME_PORT_CODE)).thenReturn(Optional.of(port));
    when(portGrid.getCell(port)).thenReturn(new Cell(0, 0));
    return portGrid;
  }

  /**
   * @return a specification of vessels with {@code behaviour} and the other
   *         {@code components},
   *         building over a simulation scope of a mocked simulation; it has no
   *         fleet, so it creates no vessel, and a mocked clock
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  static VesselSpecification specificationOf(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour,
    final ComponentSource<? super AgentScope<Vessel>, ?>... components
  ) {
    return specificationOf(behaviour, ImmutableList.copyOf(components));
  }

  private static VesselSpecification specificationOf(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour,
    final ImmutableList<
      ComponentSource<? super AgentScope<Vessel>, ?>
    > components
  ) {
    return new VesselSpecification(
      SimulationScope.of(mock(Simulation.class)),
      null,
      mock(Clock.class),
      behaviour,
      components
        .stream()
        .map(SpecificationFixtures::resolving)
        .collect(ImmutableList.toImmutableList())
    );
  }

  /**
   * @return a vessel {@code "vessel"} constructed by a fleet over
   *         {@code schedule}, {@code vesselField} and {@code portGrid}, with
   *         an account, {@code behaviour} and the other {@code components},
   *         but no attribute and no component built yet
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  static Vessel newVessel(
    final TemporalSchedule schedule,
    final VesselField vesselField,
    final PortGrid portGrid,
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends Task<Vessel>
    > behaviour,
    final ComponentSource<? super AgentScope<Vessel>, ?>... components
  ) {
    return new Fleet(
      schedule,
      new SimpleEventManager(),
      vesselField,
      portGrid
    ).createVessel("vessel", specificationOf(behaviour, components));
  }

  /** Builds a component that resolves an input without reading it. */
  static AgentLevelFactory<Vessel, Object> resolving(
    final ComponentSource<? super AgentScope<Vessel>, ?> source
  ) {
    return vesselComponentFactory(scope -> resolve(source, scope));
  }

  /** @return a scenario for round-trip tests of its vessel's components */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static Scenario scenarioHolding(
    final Factory<? super AgentScope<Vessel>, ?>... components
  ) {
    return Scenario.builder()
      .component(
        "specification",
        Factories.vesselSpecification(
          literalStandIn(),
          literalStandIn(),
          components
        )
      )
      .build();
  }

  @SuppressWarnings("unchecked")
  private static <T> Factory<SimulationScope<?>, T> literalStandIn() {
    return (Factory<SimulationScope<?>, T>) (Factory<?, ?>) object("unused");
  }
}
