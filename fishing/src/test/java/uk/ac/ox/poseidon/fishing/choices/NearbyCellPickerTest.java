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
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import ec.util.MersenneTwisterFast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.predicates.CellIsActiveWater;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;
import uk.ac.ox.poseidon.geography.routes.ShortestRouteFinder;

class NearbyCellPickerTest {

  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    6,
    4,
    new Envelope(0, 6, 0, 4)
  );
  private static final Cell CENTRE_CELL = new Cell(4, 2);
  private static final Double2D AGENT_POSITION = new Double2D(0.5, 0.5);
  private static final int BEYOND_THE_GRID = 10;

  private final MersenneTwisterFast rng = new MersenneTwisterFast(0);
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);
  private final RouteFinder routeFinder = mock(RouteFinder.class);

  @BeforeEach
  void setUp() {
    when(vessel.getPoint()).thenReturn(AGENT_POSITION);
    when(routeFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(routeFinder.findRoute(any(), any())).thenAnswer(invocation -> {
      final Double2D from = invocation.getArgument(0);
      final Double2D to = invocation.getArgument(1);
      return Optional.of(
        from.equals(to)
          ? new Route(List.of(from), List.of())
          : new Route(List.of(from, to), List.of(1.0))
      );
    });
  }

  private NearbyCellPicker picker(
    final Supplier<Double2D> agentPositionSupplier,
    final Picker<Cell> searchCentrePicker,
    final Predicate<? super Cell> optionPredicate,
    final int initialRadius,
    final int maximumWidening
  ) {
    return new NearbyCellPicker(
      agentPositionSupplier,
      routeFinder,
      optionPredicate::test,
      () -> initialRadius,
      () -> maximumWidening,
      searchCentrePicker,
      rng
    );
  }

  private NearbyCellPicker picker(
    final Predicate<? super Cell> optionPredicate,
    final int initialRadius,
    final int maximumWidening
  ) {
    return picker(
      () -> AGENT_POSITION,
      () -> Optional.of(CENTRE_CELL),
      optionPredicate,
      initialRadius,
      maximumWidening
    );
  }

  @Test
  void searchesAroundThePickedCellCentreAndExcludesThatCell() {
    final Set<Cell> picked = new HashSet<>();
    final NearbyCellPicker picker = picker(_ -> true, 1, 0);

    for (int i = 0; i < 200; i++) {
      picked.add(picker.pick().orElseThrow());
    }

    assertThat(picked).doesNotContain(CENTRE_CELL);
    assertThat(picked).containsExactlyInAnyOrder(
      new Cell(3, 1),
      new Cell(4, 1),
      new Cell(5, 1),
      new Cell(3, 2),
      new Cell(5, 2),
      new Cell(3, 3),
      new Cell(4, 3),
      new Cell(5, 3)
    );
  }

  @Test
  void fallsBackToTheAgentsPositionWhenNoPickerIsGiven() {
    final Double2D coastPoint = new Double2D(1.0, 0.5);
    final NearbyCellPicker picker = picker(
      () -> coastPoint,
      null,
      cell -> true,
      1,
      0
    );
    final Set<Cell> picked = new HashSet<>();

    for (int i = 0; i < 200; i++) {
      picked.add(picker.pick().orElseThrow());
    }

    assertThat(picked).containsExactlyInAnyOrder(
      new Cell(0, 0),
      new Cell(1, 0),
      new Cell(0, 1),
      new Cell(1, 1)
    );
  }

  @Test
  void fallsBackToTheAgentsPositionWhenThePickerGivesNothing() {
    final NearbyCellPicker picker = picker(
      () -> new Double2D(0.5, 0.5),
      Optional::empty,
      cell -> true,
      1,
      0
    );
    final Set<Cell> picked = new HashSet<>();

    for (int i = 0; i < 200; i++) {
      picked.add(picker.pick().orElseThrow());
    }

    assertThat(picked).containsExactlyInAnyOrder(
      new Cell(1, 0),
      new Cell(0, 1),
      new Cell(1, 1)
    );
  }

  @Test
  void asksForARouteBeforeTestingEligibility() {
    final Cell candidate = new Cell(5, 2);
    @SuppressWarnings("unchecked")
    final Function<Cell, Boolean> eligibility = mock(Function.class);
    when(eligibility.apply(candidate)).thenReturn(true);
    final NearbyCellPicker picker = new NearbyCellPicker(
      () -> AGENT_POSITION,
      routeFinder,
      eligibility,
      () -> 1,
      () -> 0,
      () -> Optional.of(CENTRE_CELL),
      rng
    );
    doAnswer(invocation -> {
      final Double2D to = invocation.getArgument(1);
      return to.equals(candidate.getPoint())
        ? Optional.of(new Route(List.of(AGENT_POSITION, to), List.of(1.0)))
        : Optional.empty();
    })
      .when(routeFinder)
      .findRoute(any(), any());

    assertThat(picker.pick()).contains(candidate);
    final InOrder order = inOrder(routeFinder, eligibility);
    order.verify(routeFinder).findRoute(AGENT_POSITION, candidate.getPoint());
    order.verify(eligibility).apply(candidate);
    verify(eligibility, never()).apply(new Cell(3, 1));
  }

  @Test
  void biologicalEligibilityRestrictsDestinationsWithoutBlockingTravel() {
    final var modelGrid = ModelGrid.create(
      4,
      1,
      new Envelope(0, 4, 0, 1)
    ).withActiveCells(List.of(new Cell(0, 0), new Cell(3, 0)));
    final var bathymetricGrid = new DefaultBathymetricGrid(
      modelGrid,
      new double[][] { { -1 }, { -1 }, { -1 }, { -1 } }
    );
    final var shortestRouteFinder = new ShortestRouteFinder(bathymetricGrid);
    final var cellIsActiveWater = new CellIsActiveWater(bathymetricGrid);
    final var picker = new NearbyCellPicker(
      () -> new Double2D(0.5, 0.5),
      shortestRouteFinder,
      cell -> cellIsActiveWater.apply(null, cell),
      () -> 3,
      () -> 0,
      () -> Optional.of(new Cell(0, 0)),
      rng
    );

    assertThat(picker.pick()).contains(new Cell(3, 0));
  }

  @Test
  void skipsUnreachableCutOffBayCells() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { -1, 0, -1 },
      { 0, 0, 0 },
      { -1, 0, -1 }
    });
    final var shortestRouteFinder = new ShortestRouteFinder(bathymetricGrid);
    final var picker = new NearbyCellPicker(
      () -> new Double2D(0.5, 0.5),
      shortestRouteFinder,
      _ -> true,
      () -> 2,
      () -> 0,
      () -> Optional.of(new Cell(1, 1)),
      rng
    );

    assertThat(picker.pick()).contains(new Cell(0, 0));
  }

  @Test
  void widensOneCellAtATimeWithoutRetestingEarlierCells() {
    final Cell nearCell = new Cell(5, 2);
    final Cell farCell = new Cell(2, 2);
    final List<Cell> tested = new ArrayList<>();
    doAnswer(invocation -> {
      final Double2D to = invocation.getArgument(1);
      return to.equals(nearCell.getPoint()) || to.equals(farCell.getPoint())
        ? Optional.of(new Route(List.of(AGENT_POSITION, to), List.of(1.0)))
        : Optional.empty();
    })
      .when(routeFinder)
      .findRoute(any(), any());

    final Optional<Cell> picked = picker(
      cell -> tested.add(cell) && cell.equals(farCell),
      1,
      BEYOND_THE_GRID
    ).pick();

    assertThat(picked).contains(farCell);
    assertThat(tested).containsExactly(nearCell, farCell);
  }

  @Test
  void widensFromAFractionalPositionWithoutRetestingOrSkippingCells() {
    final Double2D portPoint = new Double2D(2.3, 1.0);
    final List<Cell> tested = new ArrayList<>();
    final NearbyCellPicker picker = picker(
      () -> portPoint,
      null,
      cell -> {
        tested.add(cell);
        return false;
      },
      0,
      BEYOND_THE_GRID
    );

    assertThat(picker.pick()).isEmpty();
    assertThat(tested)
      .hasSize(MODEL_GRID.getGridWidth() * MODEL_GRID.getGridHeight())
      .doesNotHaveDuplicates();
  }

  @Test
  void stopsWideningAfterTheMaximumWidening() {
    final Cell farCell = new Cell(0, 2);
    final Optional<Cell> picked = picker(farCell::equals, 1, 2).pick();

    assertThat(picked).isEmpty();
  }

  @Test
  void findsACellAtTheMaximumWidening() {
    final Cell targetCell = new Cell(1, 2);

    assertThat(picker(targetCell::equals, 1, 2).pick()).contains(targetCell);
  }

  @Test
  void picksUniformlyAtRandomAmongTheCandidates() {
    final List<Cell> candidates = List.of(
      new Cell(3, 2),
      new Cell(5, 2),
      new Cell(3, 3),
      new Cell(5, 3)
    );
    final NearbyCellPicker picker = picker(candidates::contains, 1, 0);
    final Map<Cell, Integer> counts = new HashMap<>();
    final int draws = 10_000;
    for (int i = 0; i < draws; i++) {
      counts.merge(picker.pick().orElseThrow(), 1, Integer::sum);
    }

    assertThat(counts).containsOnlyKeys(candidates);
    counts
      .values()
      .forEach(count ->
        assertThat((double) count / draws).isCloseTo(0.25, within(0.02))
      );
  }

  @Test
  void doesNotOverflowWithAnUnboundedWidening() {
    final Cell cornerCell = new Cell(0, 0);

    assertThat(
      picker(cornerCell::equals, 1, Integer.MAX_VALUE).pick()
    ).contains(cornerCell);
  }

  @Test
  void rejectsANegativeSearchRadius() {
    final NearbyCellPicker picker = picker(_ -> true, -1, 0);

    assertThatIllegalArgumentException().isThrownBy(picker::pick);
  }

  @Test
  void rejectsANegativeMaximumWidening() {
    final NearbyCellPicker picker = picker(_ -> true, 1, -1);

    assertThatIllegalArgumentException().isThrownBy(picker::pick);
  }

  @Test
  void readsTheMaximumWideningOnEachPick() {
    final Cell targetCell = new Cell(1, 2);
    final AtomicInteger maximumWidening = new AtomicInteger(0);
    final NearbyCellPicker picker = new NearbyCellPicker(
      () -> AGENT_POSITION,
      routeFinder,
      targetCell::equals,
      () -> 1,
      maximumWidening::get,
      () -> Optional.of(CENTRE_CELL),
      rng
    );

    final Optional<Cell> pickedBeforeWidening = picker.pick();
    maximumWidening.set(2);
    final Optional<Cell> pickedAfterWidening = picker.pick();

    assertThat(pickedBeforeWidening).isEmpty();
    assertThat(pickedAfterWidening).contains(targetCell);
  }

  @Test
  void eachVesselsPickerAsksItsOwnAgentPositionAndPredicate() {
    when(otherVessel.getPoint()).thenReturn(new Double2D(4.5, 2.5));
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
    final NearbyCellPickerFactory<Vessel> factory =
      new NearbyCellPickerFactory<>(
        globally(routeFinder),
        globalReporter((final Vessel pickedFor, final Cell cell) ->
          pickedFor == vessel
            ? cell.equals(new Cell(1, 0))
            : cell.equals(new Cell(5, 2))
        ),
        globalReporter((_, _) -> 1),
        globalReporter((_, _) -> 0),
        null,
        globally(rng)
      );
    final SimulationScope<?> simulationScope = mock(SimulationScope.class);

    assertThat(
      resolve(factory, AgentScope.of(simulationScope, vessel)).get().pick()
    ).contains(new Cell(1, 0));
    assertThat(
      resolve(factory, AgentScope.of(simulationScope, otherVessel)).get().pick()
    ).contains(new Cell(5, 2));
  }

  @Test
  void zeroRadiusWithZeroWideningSearchesNothingWhenCentredOnACell() {
    final NearbyCellPicker picker = picker(_ -> true, 0, 0);

    assertThat(picker.pick()).isEmpty();
    verify(routeFinder, never()).findRoute(eq(AGENT_POSITION), any());
  }
}
