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
import static tech.units.indriya.unit.Units.KILOMETRE_PER_HOUR;
import static tech.units.indriya.unit.Units.LITRE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.quantities.Factories.speedOf;
import static uk.ac.ox.poseidon.core.quantities.Factories.volumeOf;
import static uk.ac.ox.poseidon.fishing.catches.disposition.Factories.proportionallyLimitingBiomassToHold;
import static uk.ac.ox.poseidon.fishing.vessels.engines.Factories.simpleEngine;
import static uk.ac.ox.poseidon.fishing.vessels.tanks.Factories.infiniteFuelTank;

import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Two vessels given the same factory have a part each, even when the parts are
 * identical and hold no state.
 */
class VesselPartsTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel firstVessel = mock(Vessel.class);
  private final Vessel secondVessel = mock(Vessel.class);

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(firstVessel.getFactoryComponents()).thenReturn(new Components());
    when(secondVessel.getFactoryComponents()).thenReturn(new Components());
  }

  static Stream<Factory<? super AgentScope<Vessel>, ?>> partFactories() {
    return Stream.of(
      simpleEngine(speedOf(10, KILOMETRE_PER_HOUR), volumeOf(2, LITRE)),
      infiniteFuelTank(),
      proportionallyLimitingBiomassToHold()
    );
  }

  @ParameterizedTest
  @MethodSource("partFactories")
  void eachVesselHasItsOwnPart(
    final Factory<? super AgentScope<Vessel>, ?> partFactory
  ) {
    final var scope = SimulationScope.of(simulation);
    final var firstScope = AgentScope.of(scope, firstVessel);
    final var secondScope = AgentScope.of(scope, secondVessel);

    final Object firstPart = resolve(partFactory, firstScope).get();
    final Object secondPart = resolve(partFactory, secondScope).get();

    assertThat(firstPart).isNotSameAs(secondPart);
    assertThat(resolve(partFactory, firstScope).get()).isSameAs(firstPart);
  }
}
