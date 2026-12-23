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

package uk.ac.ox.poseidon.fishing.trips;

import static com.badlogic.gdx.ai.btree.Task.Status.FAILED;
import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.fishing.choices.Factories.alwaysPick;
import static uk.ac.ox.poseidon.fishing.choices.Factories.randomPicker;
import static uk.ac.ox.poseidon.fishing.tasks.destinations.Factories.planTrip;
import static uk.ac.ox.poseidon.fishing.trips.Factories.basicTripPlanner;
import static uk.ac.ox.poseidon.fishing.trips.Factories.plannedDepartureDateTime;
import static uk.ac.ox.poseidon.fishing.trips.Factories.plannedInitialDestination;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.scenarioHolding;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.currentCell;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.tasks.destinations.PlanTripFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselSpecificationFactory;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class TripPlanningTest {

  private static final Cell FIRST_CELL = new Cell(1, 2);
  private static final Cell SECOND_CELL = new Cell(3, 4);
  private static final LocalDateTime FIRST_DEPARTURE = LocalDateTime.of(
    2026,
    1,
    1,
    8,
    0
  );
  private static final LocalDateTime SECOND_DEPARTURE =
    FIRST_DEPARTURE.plusHours(2);

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(dateTime(FIRST_DEPARTURE.plusDays(1)))
    .build()
    .startNewSimulation(42);
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);
  private final AgentScope<Vessel> scope = AgentScope.of(
    simulationScope,
    vessel
  );
  private final AtomicReference<Optional<Cell>> eligibleCell =
    new AtomicReference<>(Optional.of(FIRST_CELL));

  @BeforeEach
  void setUp() {
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void replacesThePlanWithTheLatestPickAndClearsItWhenNoCellIsEligible() {
    final var factory = basicTripPlanner(
      randomPicker(
        globalReporter((final Vessel planningVessel, final Object argument) ->
          planningVessel == vessel
            ? eligibleCell.get().stream().toList()
            : List.of(SECOND_CELL)
        )
      ),
      globalReporter(
        (final Vessel planningVessel, final Destination destination) ->
          planningVessel == vessel && destination.equals(FIRST_CELL)
            ? FIRST_DEPARTURE
            : SECOND_DEPARTURE
      )
    );
    final var tripPlanner = resolve(factory, scope).get();
    final var otherTripPlanner = resolve(
      factory,
      AgentScope.of(simulationScope, otherVessel)
    ).get();

    assertThat(tripPlanner.getPlan()).isEmpty();
    tripPlanner.planTrip();
    assertThat(resolve(factory, scope).get().getPlan()).contains(
      new BasicTripPlan<>(FIRST_CELL, FIRST_DEPARTURE)
    );
    assertThat(otherTripPlanner.getPlan()).isEmpty();
    otherTripPlanner.planTrip();

    eligibleCell.set(Optional.of(SECOND_CELL));
    tripPlanner.planTrip();
    assertThat(tripPlanner.getPlan()).contains(
      new BasicTripPlan<>(SECOND_CELL, SECOND_DEPARTURE)
    );

    eligibleCell.set(Optional.empty());
    tripPlanner.planTrip();
    assertThat(tripPlanner.getPlan()).isEmpty();
    assertThat(otherTripPlanner.getPlan()).contains(
      new BasicTripPlan<>(SECOND_CELL, SECOND_DEPARTURE)
    );
  }

  @Test
  void taskAndReportersShareTheHeldPlanEvenAfterItsDeparture() {
    final var factory = basicTripPlanner(
      randomPicker(
        globalReporter((final Vessel vessel, final Object argument) ->
          eligibleCell.get().stream().toList()
        )
      ),
      globalReporter((final Vessel vessel, final Cell cell) -> FIRST_DEPARTURE)
    );
    final var task = resolve(planTrip(factory), scope).get();
    final var initialDestination = resolve(
      plannedInitialDestination(factory),
      scope
    ).get();
    final var departureDateTime = resolve(
      plannedDepartureDateTime(factory),
      scope
    ).get();

    assertNoPlanHeld(initialDestination, departureDateTime);

    assertThat(task.execute()).isEqualTo(SUCCEEDED);
    final Cell cell = initialDestination.apply(vessel, null);
    assertThat(cell).isEqualTo(FIRST_CELL);
    assertThat(departureDateTime.apply(vessel, null)).isEqualTo(
      FIRST_DEPARTURE
    );
    assertThat(resolve(now(), scope).get().apply(vessel, null)).isAfter(
      FIRST_DEPARTURE
    );

    eligibleCell.set(Optional.empty());
    assertThat(task.execute()).isEqualTo(FAILED);
    assertNoPlanHeld(initialDestination, departureDateTime);
  }

  @Test
  void yamlRoundTripPreservesTheFactoriesAndTheirSharedPlanner() {
    final var factory = basicTripPlanner(alwaysPick(currentCell()), now());
    final Scenario scenario = scenarioHolding(
      factory,
      planTrip(factory),
      plannedInitialDestination(factory),
      plannedDepartureDateTime(factory)
    );

    final String yaml = new ScenarioWriter().write(scenario);
    final Scenario loaded = new ScenarioLoader().load(yaml);
    final var specification = (VesselSpecificationFactory) loaded
      .getComponents()
      .get("specification");
    final var components = specification.getAdditionalComponents();

    assertThat(new ScenarioWriter().write(loaded)).isEqualTo(yaml);
    assertThat(components).hasSize(4);
    final var planner = components.get(0);
    assertThat(planner).isInstanceOf(BasicTripPlannerFactory.class);
    assertThat(((PlanTripFactory) components.get(1)).getTripPlanner()).isSameAs(
      planner
    );
    assertThat(
      (
        (PlannedInitialDestinationFactory<?, ?, ?>) components.get(2)
      ).getTripPlanner()
    ).isSameAs(planner);
    assertThat(
      (
        (PlannedDepartureDateTimeFactory<?, ?>) components.get(3)
      ).getTripPlanner()
    ).isSameAs(planner);
  }

  private void assertNoPlanHeld(
    final Reporter<? super Vessel, Object, ?> initialDestination,
    final Reporter<? super Vessel, Object, ?> departureDateTime
  ) {
    assertThatIllegalStateException().isThrownBy(() ->
      initialDestination.apply(vessel, null)
    );
    assertThatIllegalStateException().isThrownBy(() ->
      departureDateTime.apply(vessel, null)
    );
  }
}
