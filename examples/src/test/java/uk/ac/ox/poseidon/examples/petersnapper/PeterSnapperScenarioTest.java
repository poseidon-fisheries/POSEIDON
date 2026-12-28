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

package uk.ac.ox.poseidon.examples.petersnapper;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.examples.petersnapper.Factories.totalLandingsPerYearAccumulator;
import static uk.ac.ox.poseidon.examples.petersnapper.PeterSnapperCatchabilityCalibration.CATCHABILITY_PROPERTY;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.fishing.choices.EpsilonGreedyPickerFactory;
import uk.ac.ox.poseidon.fishing.choices.FallbackPickerFactory;
import uk.ac.ox.poseidon.fishing.choices.GreedyPickerFactory;
import uk.ac.ox.poseidon.fishing.choices.NearbyCellPickerFactory;
import uk.ac.ox.poseidon.fishing.choices.RandomPickerFactory;
import uk.ac.ox.poseidon.fishing.tasks.branches.DoFallbackFactory;
import uk.ac.ox.poseidon.fishing.tasks.branches.DoSequenceFactory;
import uk.ac.ox.poseidon.fishing.tasks.destinations.PlanTripFactory;
import uk.ac.ox.poseidon.fishing.trips.BasicTripPlannerFactory;
import uk.ac.ox.poseidon.fishing.trips.FishingTripStartEvent;
import uk.ac.ox.poseidon.fishing.trips.TripEndEvent;
import uk.ac.ox.poseidon.fishing.vessels.DockingEvent;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselSpecificationFactory;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.routes.ShortestRouteFinder;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class PeterSnapperScenarioTest {

  @Test
  void runsAStep() {
    final Simulation simulation = new PeterSnapperScenario()
      .get()
      .startNewSimulation();
    simulation.step();
    assertThat(simulation.schedule.getSteps()).isEqualTo(1);
  }

  // Runs whole trips, so that the checks made along a trip (arrival in port
  // before landing and before the trip ends) catch tasks missing from, or
  // misplaced in, the behaviour tree.
  @Test
  void endsATrip() {
    final Simulation simulation = new PeterSnapperScenario()
      .get()
      .startNewSimulation();
    final AtomicBoolean tripEnded = new AtomicBoolean(false);
    simulation
      .getEventManager()
      .addListener(
        new SimpleListener<>(TripEndEvent.class, event -> tripEnded.set(true))
      );
    for (int day = 0; day < 30 && !tripEnded.get(); day++) {
      simulation.getTemporalSchedule().stepFor(simulation, Period.ofDays(1));
    }
    assertThat(tripEnded).isTrue();
  }

  // As in legacy POSEIDON, a vessel created at port stays there for 12 hours
  // before its first trip.
  @Test
  void firstTripsStartTwelveHoursAfterCreation() {
    final Simulation simulation = new PeterSnapperScenario()
      .get()
      .startNewSimulation();
    final List<LocalDateTime> tripStartDateTimes = new ArrayList<>();
    simulation
      .getEventManager()
      .addListener(
        new SimpleListener<>(FishingTripStartEvent.class, event ->
          tripStartDateTimes.add(event.getStartDateTime())
        )
      );
    simulation.getTemporalSchedule().stepFor(simulation, Period.ofDays(1));
    assertThat(tripStartDateTimes)
      .isNotEmpty()
      .containsOnly(
        simulation.getTemporalSchedule().getStartingDateTime().plusHours(12)
      );
  }

  // As in legacy POSEIDON, a vessel back from a trip stays at port for 12
  // hours, counted from its docking, before its next trip.
  @Test
  void laterTripsStartTwelveHoursAfterDocking() {
    final Simulation simulation = new PeterSnapperScenario()
      .get()
      .startNewSimulation();
    final Map<Vessel, LocalDateTime> lastDockingDateTimes = new HashMap<>();
    final List<Duration> timesAtPort = new ArrayList<>();
    simulation
      .getEventManager()
      .addListener(
        new SimpleListener<>(DockingEvent.class, event ->
          lastDockingDateTimes.put(event.getVessel(), event.getDateTime())
        )
      );
    simulation.getEventManager().addListener(
      new SimpleListener<>(FishingTripStartEvent.class, event -> {
        final LocalDateTime lastDockingDateTime = lastDockingDateTimes.get(
          event.getVessel()
        );
        if (lastDockingDateTime != null) {
          timesAtPort.add(
            Duration.between(lastDockingDateTime, event.getStartDateTime())
          );
        }
      })
    );
    simulation.getTemporalSchedule().stepFor(simulation, Period.ofDays(60));
    assertThat(timesAtPort).isNotEmpty().containsOnly(Duration.ofHours(12));
  }

  // Each run hands out identity hash codes, so a result that depended on
  // them (iterating a HashMap keyed by vessels, say) would differ between
  // these runs.
  @Test
  void sameSeedGivesSameLandings() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final Map<Integer, Double> firstLandings = landingsForAYear(scenario);
    assertThat(landingsForAYear(scenario)).isEqualTo(firstLandings);
    assertThat(landingsForAYear(new PeterSnapperScenario().get())).isEqualTo(
      firstLandings
    );
  }

  // Stored from a run, so that a change that was meant to keep behaviour
  // and does not fails here. A change meant to alter the draws replaces
  // these values and says why. These values changed when vessels began to
  // learn from their own and their friends' trip outcomes through one memory
  // of the last received profit per hour, which draws differently from the
  // earlier tables, evaluator and imitation. They changed again when travel
  // and exponential durations began to round up to whole seconds, and when
  // overflow from the hold began to die rather than returning to the sea, and
  // again when a vessel began to draw a new search radius each time it explores
  // instead of keeping one for the whole run, again when vessels began to
  // sail shortest water routes between points from coastal port points, and
  // again when exploring and greedy destination choice began to allow only
  // active water cells between 30 and 800 m deep rather than accepting NaN
  // carrying capacities.
  @Test
  void landingsMatchTheBaseline() {
    assertThat(landingsForAYear(new PeterSnapperScenario().get())).isEqualTo(
      Map.of(1, 2.908301877693482E7)
    );
  }

  // The loader builds every factory through its builder, so this also checks
  // that each factory in the scenario has one that sets all its properties
  @Test
  void aScenarioWrittenAndLoadedAgainIsTheSame() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final String yaml = new ScenarioWriter().write(scenario);
    final Scenario loaded = new ScenarioLoader().load(yaml);
    assertThat(new ScenarioWriter().write(loaded)).isEqualTo(yaml);
    assertThat(landingsForAYear(loaded)).isEqualTo(landingsForAYear(scenario));
  }

  @Test
  void simulationsRunInParallelGiveTheirSequentialLandings() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final Map<Integer, Double> sequentialLandings = landingsForAYear(scenario);
    final List<Map<Integer, Double>> parallelLandings = IntStream.range(0, 4)
      .parallel()
      .mapToObj(_ -> landingsForAYear(scenario))
      .toList();
    assertThat(parallelLandings).containsOnly(sequentialLandings);
  }

  // Building and stepping a simulation must not change the scenario's
  // factories, which every simulation of the scenario shares.
  @Test
  void runningASimulationLeavesTheScenarioUnchanged() {
    final Scenario scenario = new PeterSnapperScenario().get();
    // A new writer each time: one writer keeps numbering its anchors
    final String before = new ScenarioWriter().write(scenario);
    landingsForAYear(scenario);
    assertThat(new ScenarioWriter().write(scenario)).isEqualTo(before);
  }

  // Calibration varies the gear's proportion through this address, a scenario
  // component's value. The derived scenario must be the one written with the
  // value set: the component, the gear and the vessel components above it replaced
  // wherever they are shared, nothing else changed.
  @Test
  void theCalibratedAddressDerivesTheScenarioWithTheValueSet() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final String yaml = new ScenarioWriter().write(scenario);
    final String yamlWithTheValueSet = yaml.replace(
      "value: 6.41964E-4",
      "value: 0.001"
    );
    assertThat(yamlWithTheValueSet).isNotEqualTo(yaml);

    final Scenario derived = scenario.with(CATCHABILITY_PROPERTY, 0.001);

    assertThat(new ScenarioWriter().write(derived)).isEqualTo(
      yamlWithTheValueSet
    );
    assertThat(landingsFor(derived, Period.ofDays(60)))
      .isNotEmpty()
      .isEqualTo(
        landingsFor(
          new ScenarioLoader().load(yamlWithTheValueSet),
          Period.ofDays(60)
        )
      );
    assertThat(new ScenarioWriter().write(scenario)).isEqualTo(yaml);
  }

  @Test
  void runsWithSeveralSeedsWithoutSendingVesselsIntoTheCutOffBay() {
    final Scenario scenario = new PeterSnapperScenario().get();

    for (int seed = 0; seed < 5; seed++) {
      final Simulation simulation = scenario.startNewSimulation(seed);
      try {
        final BathymetricGrid bathymetricGrid = simulation.getComponent(
          BathymetricGrid.class
        );
        final Ports ports = simulation.getComponent(Ports.class);
        final ShortestRouteFinder routeFinder = new ShortestRouteFinder(
          bathymetricGrid
        );
        final var portPoints = ports.stream().map(Port::getPoint).toList();
        final List<Cell> unreachableWaterCells = bathymetricGrid
          .getWaterCells()
          .filter(cell ->
            portPoints
              .stream()
              .allMatch(portPoint ->
                routeFinder.findRoute(portPoint, cell.getPoint()).isEmpty()
              )
          )
          .toList();
        assertThat(unreachableWaterCells).isNotEmpty();

        final List<Cell> visitedUnreachable = new ArrayList<>();
        simulation.getEventManager().addListener(
          new SimpleListener<>(FishingTripStartEvent.class, event -> {
            final var destination = event
              .getVessel()
              .getCurrentTrip()
              .getDestination();
            if (
              destination instanceof final Cell cell &&
              unreachableWaterCells.contains(cell)
            ) {
              visitedUnreachable.add(cell);
            }
          })
        );
        simulation.getTemporalSchedule().stepFor(simulation, Period.ofYears(1));

        assertThat(visitedUnreachable).isEmpty();
      } finally {
        simulation.finish();
      }
    }
  }

  @Test
  void waterCellsOutsideTheDepthRangeAreNotEligibleAsDestinations() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final VesselSpecificationFactory vesselSpecification = scenario.component(
      "vesselSpecification",
      VesselSpecificationFactory.class
    );
    final DoFallbackFactory behaviour =
      (DoFallbackFactory) vesselSpecification.getBehaviour();
    final DoSequenceFactory tripBranch = (DoSequenceFactory) behaviour
      .getChildren()
      .get(1);
    final PlanTripFactory planTrip = (PlanTripFactory) tripBranch
      .getChildren()
      .get(0);
    final BasicTripPlannerFactory<?, ?> tripPlanner = (BasicTripPlannerFactory<
      ?,
      ?
    >) (Object) planTrip.getTripPlanner();
    final EpsilonGreedyPickerFactory<?, ?> destinationPicker =
      (EpsilonGreedyPickerFactory<
        ?,
        ?
      >) (Object) tripPlanner.getInitialDestinationPicker();
    final NearbyCellPickerFactory<?> nearbyPicker =
      (NearbyCellPickerFactory<?>) (Object) destinationPicker.getExplorer();
    final FallbackPickerFactory<?, ?> fallbackPicker = (FallbackPickerFactory<
      ?,
      ?
    >) (Object) nearbyPicker.getSearchCentrePicker();
    final RandomPickerFactory<?, ?> randomPicker = (RandomPickerFactory<
      ?,
      ?
    >) (Object) fallbackPicker.getPickers().get(1);
    final GreedyPickerFactory<?, ?> greedyPicker = (GreedyPickerFactory<
      ?,
      ?
    >) (Object) destinationPicker.getExploiter();

    final Simulation simulation = scenario.startNewSimulation(0);
    try {
      final SimulationScope<Void> simulationScope = SimulationScope.of(
        simulation
      );
      final BathymetricGrid bathymetricGrid = simulation.getComponent(
        BathymetricGrid.class
      );
      final List<Cell> shallowWaterCells = bathymetricGrid
        .getActiveWaterCells()
        .filter(cell -> bathymetricGrid.getDepth(cell) < 30)
        .toList();
      final List<Cell> deepWaterCells = bathymetricGrid
        .getActiveWaterCells()
        .filter(cell -> bathymetricGrid.getDepth(cell) > 800)
        .toList();
      final List<Cell> habitatCells = bathymetricGrid
        .getActiveWaterCells()
        .filter(cell -> {
          final double depth = bathymetricGrid.getDepth(cell);
          return depth >= 30 && depth <= 800;
        })
        .toList();
      assertThat(shallowWaterCells).isNotEmpty();
      assertThat(deepWaterCells).isNotEmpty();
      assertThat(habitatCells).isNotEmpty();

      for (final var criterionFactory : List.of(
        nearbyPicker.getCellEligibilityCriterion(),
        randomPicker.getOptionEligibilityCriterion(),
        greedyPicker.getOptionEligibilityCriterion()
      )) {
        @SuppressWarnings("unchecked")
        final Reporter<Object, Cell, Boolean> criterion = (Reporter<
          Object,
          Cell,
          Boolean
        >) resolve(criterionFactory, simulationScope).get();
        assertThat(
          criterion.apply(null, shallowWaterCells.getFirst())
        ).isFalse();
        assertThat(criterion.apply(null, deepWaterCells.getFirst())).isFalse();
        assertThat(criterion.apply(null, habitatCells.getFirst())).isTrue();
      }
    } finally {
      simulation.finish();
    }
  }

  @Test
  void firstDestinationOfEveryTripIsInSnapperHabitatDepthRange() {
    final Scenario scenario = new PeterSnapperScenario().get();
    final Simulation simulation = scenario.startNewSimulation(0);
    try {
      final BathymetricGrid bathymetricGrid = simulation.getComponent(
        BathymetricGrid.class
      );
      final List<Cell> destinations = new ArrayList<>();
      simulation.getEventManager().addListener(
        new SimpleListener<>(FishingTripStartEvent.class, event -> {
          final var destination = event
            .getVessel()
            .getCurrentTrip()
            .getDestination();
          assertThat(destination).isInstanceOf(Cell.class);
          destinations.add((Cell) destination);
        })
      );

      simulation.getTemporalSchedule().stepFor(simulation, Period.ofYears(1));

      assertThat(destinations)
        .isNotEmpty()
        .allSatisfy(cell -> {
          assertThat(bathymetricGrid.isActiveWater(cell)).isTrue();
          assertThat(bathymetricGrid.getDepth(cell)).isBetween(30.0, 800.0);
        });
    } finally {
      simulation.finish();
    }
  }

  private static Map<Integer, Double> landingsForAYear(
    final Scenario scenario
  ) {
    return landingsFor(scenario, Period.ofYears(1));
  }

  private static Map<Integer, Double> landingsFor(
    final Scenario scenario,
    final Period period
  ) {
    final Simulation simulation = scenario
      .withComponent("totalLandingsPerYear", totalLandingsPerYearAccumulator())
      .startNewSimulation(0);
    try {
      simulation.getTemporalSchedule().stepFor(simulation, period);
      return Map.copyOf(
        simulation.getComponent(TotalLandingsPerYearAccumulator.class).get()
      );
    } finally {
      simulation.finish();
    }
  }
}
