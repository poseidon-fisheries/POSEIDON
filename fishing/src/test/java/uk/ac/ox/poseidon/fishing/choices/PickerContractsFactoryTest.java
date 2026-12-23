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

package uk.ac.ox.poseidon.fishing.choices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.utils.Factories.object;
import static uk.ac.ox.poseidon.fishing.choices.Factories.alwaysPick;
import static uk.ac.ox.poseidon.fishing.choices.Factories.epsilonGreedyPicker;
import static uk.ac.ox.poseidon.fishing.choices.Factories.fallbackPicker;
import static uk.ac.ox.poseidon.fishing.choices.Factories.greedyPicker;
import static uk.ac.ox.poseidon.fishing.choices.Factories.memoryBasedOptionValues;
import static uk.ac.ox.poseidon.fishing.choices.Factories.nearbyCellPicker;
import static uk.ac.ox.poseidon.fishing.choices.Factories.numbersByCell;
import static uk.ac.ox.poseidon.fishing.choices.Factories.randomPicker;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.scenarioHolding;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.currentCell;
import static uk.ac.ox.poseidon.geography.bathymetry.Factories.uniformBathymetricGrid;
import static uk.ac.ox.poseidon.geography.distance.Factories.cartesianDistanceCalculator;
import static uk.ac.ox.poseidon.geography.grids.Factories.modelGrid;
import static uk.ac.ox.poseidon.geography.paths.Factories.pathFinder;
import static uk.ac.ox.poseidon.geography.ports.Factories.portGrid;

import ec.util.MersenneTwisterFast;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselSpecificationFactory;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.paths.PathFinderFactory;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class PickerContractsFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);
  private final AgentScope<Vessel> scope = AgentScope.of(
    SimulationScope.of(simulation),
    vessel
  );

  @BeforeEach
  void setUp() {
    simulation.random = new MersenneTwisterFast(42);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void alwaysPickFollowsTheReportedOption() {
    final Cell firstCell = new Cell(1, 2);
    final Cell secondCell = new Cell(2, 3);
    when(vessel.getCell()).thenReturn(firstCell, secondCell);

    final var picker = resolve(alwaysPick(currentCell()), scope).get();

    assertThat(picker.pick()).contains(firstCell);
    assertThat(picker.pick()).contains(secondCell);
  }

  @Test
  void directMemoryReadingFeedsAnUnfilteredGreedyPicker() {
    final var memory = numbersByCell();
    final Cell cell = new Cell(2, 3);
    resolve(memory, scope)
      .get()
      .forPartitionOf(vessel)
      .record(
        cell,
        -4.0,
        LocalDateTime.of(2026, 1, 1, 0, 0),
        new KeepLastReceived<>()
      );
    final var values = memoryBasedOptionValues(memory);
    final Map<Cell, Double> visited = new LinkedHashMap<>();
    resolve(values, scope).get().forEachEntry(visited::put);
    assertThat(visited).containsExactly(Map.entry(cell, -4.0));
    assertThat(resolve(greedyPicker(values), scope).get().pick()).contains(
      cell
    );
  }

  @Test
  void epsilonAndFallbackFactoriesAcceptNonCellOptions() {
    final EpsilonGreedyPickerFactory<Vessel, Integer> factory =
      new EpsilonGreedyPickerFactory<>(
        constant(0.0),
        alwaysPick(constant(9)),
        fallbackPicker(alwaysPick(constant(7))),
        globally(new MersenneTwisterFast(42))
      );
    assertThat(resolve(factory, scope).get().pick()).contains(7);
    assertThat(
      resolve(randomPicker(constant(List.of(7))), scope)
        .get()
        .pick()
    ).contains(7);
  }

  @Test
  void epsilonAndItsPickersReadTheirOwningVessel() {
    final Vessel otherVessel = mock(Vessel.class);
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
    final Cell exploredCell = new Cell(1, 2);
    final Cell exploitedCell = new Cell(2, 3);
    when(otherVessel.getCell()).thenReturn(exploredCell);
    final var factory = epsilonGreedyPicker(
      globalReporter((final Vessel owner, final Object argument) ->
        owner == otherVessel ? 1.0 : 0.0
      ),
      alwaysPick(currentCell()),
      alwaysPick(constant(globally(exploitedCell)))
    );
    final var otherScope = AgentScope.of(
      SimulationScope.of(simulation),
      otherVessel
    );

    assertThat(resolve(factory, scope).get().pick()).contains(exploitedCell);
    assertThat(resolve(factory, otherScope).get().pick()).contains(
      exploredCell
    );
  }

  @Test
  void directReadingAndGenericPickerCompositionSurviveYamlRoundTrip() {
    final Scenario scenario = scenarioHolding(
      memoryBasedOptionValues(numbersByCell()),
      epsilonGreedyPicker(
        0.0,
        randomPicker(constant(List.of(1, 2))),
        fallbackPicker(alwaysPick(constant(7)), alwaysPick(constant(9)))
      )
    );
    final String yaml = new ScenarioWriter().write(scenario);
    final Scenario loaded = new ScenarioLoader().load(yaml);
    assertThat(new ScenarioWriter().write(loaded)).isEqualTo(yaml);
  }

  @Test
  void nearbyCellPickerWithoutABoundFindsAnEligibleCellAtTheGridEdge() {
    final Cell edgeCell = new Cell(1, 6);
    when(vessel.getCell()).thenReturn(new Cell(1, 1));
    final var picker = nearbyCellPicker(
      rectangularWaterGridPathFinder(),
      globalReporter((final Vessel vessel, final Cell cell) ->
        cell.equals(edgeCell)
      ),
      constant(0),
      alwaysPick(currentCell())
    );

    assertThat(resolve(picker, scope).get().pick()).contains(edgeCell);
  }

  @Test
  void nearbyCellPickerKeepsMaximumWideningAbsentThroughYamlRoundTrip() {
    final var picker = nearbyCellPicker(
      rectangularWaterGridPathFinder(),
      constant(true),
      constant(0),
      alwaysPick(currentCell())
    );
    final Scenario scenario = scenarioHolding(picker);

    final String yaml = new ScenarioWriter().write(scenario);
    final Scenario loaded = new ScenarioLoader().load(yaml);
    final var specification = (VesselSpecificationFactory) loaded
      .getComponents()
      .get("specification");
    final Object loadedPicker = specification
      .getAdditionalComponents()
      .getFirst();

    assertThat(picker.getMaximumWidening()).isNull();
    assertThat(
      ((NearbyCellPickerFactory<?>) loadedPicker).getMaximumWidening()
    ).isNull();
  }

  private static PathFinderFactory rectangularWaterGridPathFinder() {
    final var grid = modelGrid(1, 0, 3, 0, 7);
    final var bathymetry = uniformBathymetricGrid(grid, 1);
    final var distance = cartesianDistanceCalculator(grid, 1);
    return pathFinder(
      bathymetry,
      portGrid(object(List.of()), bathymetry, distance),
      distance
    );
  }
}
