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

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import com.google.common.collect.ImmutableList;
import ec.util.MersenneTwisterFast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sim.field.grid.SparseGrid2D;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.distance.CartesianDistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.paths.AStarPathFinder;
import uk.ac.ox.poseidon.geography.paths.GridPathFinder;
import uk.ac.ox.poseidon.geography.ports.MutablePortGrid;
import uk.ac.ox.poseidon.geography.predicates.IsActiveWaterCell;

/**
 * The pathfinder is a mock whose accessible water neighbourhoods are stubbed
 * per centre and radius; any other neighbourhood is empty. The grid is 6 by 4
 * cells, so the search never goes beyond a radius of 6. Unless a test says
 * otherwise, the maximum widening is larger than that.
 */
class NearbyCellPickerTest {

  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    6,
    4,
    new Envelope(0, 6, 0, 4)
  );
  private static final Cell CENTRE = new Cell(4, 2);
  private static final Cell VESSEL_CELL = new Cell(0, 0);
  private static final int BEYOND_THE_GRID = 10;

  private final MersenneTwisterFast rng = new MersenneTwisterFast(0);
  private final Vessel vessel = mock(Vessel.class);
  private final GridPathFinder pathFinder = mock(GridPathFinder.class);
  private final Map<Entry<Cell, Integer>, ImmutableList<Cell>> neighbourhoods =
    new HashMap<>();
  private final List<Entry<Cell, Integer>> searched = new ArrayList<>();

  @BeforeEach
  void setUp() {
    when(vessel.getCell()).thenReturn(VESSEL_CELL);
    when(pathFinder.getModelGrid()).thenReturn(MODEL_GRID);
    when(pathFinder.getAccessibleWaterNeighbours(any(), anyInt())).thenAnswer(
      invocation -> {
        final Entry<Cell, Integer> key = entry(
          invocation.getArgument(0),
          invocation.getArgument(1)
        );
        searched.add(key);
        return neighbourhoods.getOrDefault(key, ImmutableList.of());
      }
    );
  }

  private void neighbourhood(
    final Cell centre,
    final int radius,
    final Cell... cells
  ) {
    neighbourhoods.put(entry(centre, radius), ImmutableList.copyOf(cells));
  }

  private NearbyCellPicker picker(
    final Supplier<Cell> searchCentre,
    final Predicate<? super Cell> optionPredicate,
    final int neighbourhoodSize,
    final int maximumWidening
  ) {
    return new NearbyCellPicker(
      pathFinder,
      cell -> optionPredicate.test(cell),
      () -> neighbourhoodSize,
      () -> maximumWidening,
      () -> Optional.ofNullable(searchCentre.get()),
      rng
    );
  }

  private NearbyCellPicker picker(
    final Predicate<? super Cell> optionPredicate,
    final int neighbourhoodSize,
    final int maximumWidening
  ) {
    return picker(
      () -> CENTRE,
      optionPredicate,
      neighbourhoodSize,
      maximumWidening
    );
  }

  private NearbyCellPicker picker(
    final Predicate<? super Cell> optionPredicate
  ) {
    return picker(optionPredicate, 1, BEYOND_THE_GRID);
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
    final var portGrid = new MutablePortGrid(
      bathymetricGrid,
      new SparseGrid2D(4, 1)
    );
    final var realPathFinder = new AStarPathFinder(
      bathymetricGrid,
      portGrid,
      new CartesianDistanceCalculator(modelGrid, 1)
    );
    final var isActiveWaterCell = new IsActiveWaterCell(bathymetricGrid);
    final var picker = new NearbyCellPicker(
      realPathFinder,
      cell -> isActiveWaterCell.apply(null, cell),
      () -> 3,
      () -> 0,
      () -> Optional.of(new Cell(0, 0)),
      rng
    );

    assertThat(
      realPathFinder.getAccessibleWaterNeighbours(new Cell(0, 0), 3)
    ).containsExactlyInAnyOrder(new Cell(1, 0), new Cell(2, 0), new Cell(3, 0));
    assertThat(picker.apply(null, null)).contains(new Cell(3, 0));
    assertThat(
      realPathFinder.getPath(new Cell(0, 0), new Cell(3, 0))
    ).hasValueSatisfying(path ->
      assertThat(path).containsExactly(
        new Cell(0, 0),
        new Cell(1, 0),
        new Cell(2, 0),
        new Cell(3, 0)
      )
    );
  }

  @Test
  void searchesAroundTheSearchCentre() {
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(VESSEL_CELL, 1, new Cell(0, 1));

    assertThat(
      picker(cell -> true)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(5, 2));
    assertThat(searched).containsExactly(entry(CENTRE, 1));
  }

  @Test
  void asksForTheSearchCentreAnewOnEachPick() {
    final Cell otherCentre = new Cell(1, 1);
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(otherCentre, 1, new Cell(1, 2));
    final List<Cell> centres = new ArrayList<>(List.of(CENTRE, otherCentre));
    final NearbyCellPicker picker = picker(
      centres::removeFirst,
      cell -> true,
      1,
      BEYOND_THE_GRID
    );

    assertThat(picker.apply(null, null).orElse(null)).isEqualTo(new Cell(5, 2));
    assertThat(picker.apply(null, null).orElse(null)).isEqualTo(new Cell(1, 2));
  }

  @Test
  void eachVesselsPickerSearchesAroundItsCentreWithItsPredicateAndRadius() {
    final Vessel otherVessel = mock(Vessel.class);
    final Cell otherCell = new Cell(1, 1);
    when(otherVessel.getCell()).thenReturn(otherCell);
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
    neighbourhood(VESSEL_CELL, 1, new Cell(1, 0), new Cell(0, 1));
    neighbourhood(otherCell, 1, new Cell(1, 2), new Cell(2, 1));
    final NearbyCellPickerFactory<Vessel> factory =
      new NearbyCellPickerFactory<>(
        globally(pathFinder),
        globalReporter((final Vessel pickedFor, final Cell cell) ->
          pickedFor == vessel ? cell.getY() == 0 : cell.equals(new Cell(2, 1))
        ),
        globalReporter((final Vessel pickedFor, final Object argument) -> 1),
        globalReporter(
          (final Vessel pickedFor, final Object argument) -> BEYOND_THE_GRID
        ),
        globalReporter((final Vessel pickedFor, final Object argument) ->
          Optional.of(pickedFor.getCell())
        ),
        globally(rng)
      );
    final SimulationScope<?> simulationScope = mock(SimulationScope.class);

    assertThat(
      resolve(factory, AgentScope.of(simulationScope, vessel))
        .get()
        .apply(null, null)
    ).contains(new Cell(1, 0));
    assertThat(
      resolve(factory, AgentScope.of(simulationScope, otherVessel))
        .get()
        .apply(null, null)
    ).contains(new Cell(2, 1));
  }

  @Test
  void givesNoOptionWithoutACentre() {
    final NearbyCellPicker picker = new NearbyCellPicker(
      pathFinder,
      cell -> {
        throw new AssertionError("tested eligibility");
      },
      () -> {
        throw new AssertionError("read radius");
      },
      () -> 2,
      () -> Optional.empty(),
      rng
    );
    assertThat(picker.apply(null, null)).isEmpty();
    assertThat(searched).isEmpty();
  }

  @Test
  void startsTheSearchAtTheSuppliedRadius() {
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(CENTRE, 3, new Cell(1, 2));

    assertThat(
      picker(cell -> true, 3, BEYOND_THE_GRID)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(1, 2));
    assertThat(searched).containsExactly(entry(CENTRE, 3));
  }

  @Test
  void growsTheRadiusUntilTheNeighbourhoodHasAccessibleWater() {
    neighbourhood(CENTRE, 3, new Cell(1, 2));
    neighbourhood(CENTRE, 4, new Cell(0, 2));

    assertThat(
      picker(cell -> true)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(1, 2));
    assertThat(searched).containsExactly(
      entry(CENTRE, 1),
      entry(CENTRE, 2),
      entry(CENTRE, 3)
    );
  }

  @Test
  void givesNoOptionWhenNoWaterIsAccessibleWithinTheWholeGrid() {
    assertThat(
      picker(cell -> true)
        .apply(null, null)
        .orElse(null)
    ).isNull();
    assertThat(searched).containsExactly(
      entry(CENTRE, 1),
      entry(CENTRE, 2),
      entry(CENTRE, 3),
      entry(CENTRE, 4),
      entry(CENTRE, 5),
      entry(CENTRE, 6)
    );
  }

  @Test
  void picksOnlyACellPassingThePredicate() {
    final Cell passing = new Cell(5, 3);
    neighbourhood(
      CENTRE,
      1,
      new Cell(3, 2),
      new Cell(5, 2),
      passing,
      new Cell(3, 3)
    );
    final NearbyCellPicker picker = picker(passing::equals);

    for (int i = 0; i < 100; i++) {
      assertThat(picker.apply(null, null).orElse(null)).isEqualTo(passing);
    }
  }

  @Test
  void stopsTestingCellsOnceOnePasses() {
    neighbourhood(CENTRE, 1, new Cell(3, 2), new Cell(5, 2), new Cell(3, 3));
    final List<Cell> tested = new ArrayList<>();

    picker(cell -> tested.add(cell)).apply(null, null);

    assertThat(tested).hasSize(1);
  }

  @Test
  void picksUniformlyAtRandomAmongTheCandidates() {
    final ImmutableList<Cell> candidates = ImmutableList.of(
      new Cell(3, 2),
      new Cell(5, 2),
      new Cell(3, 3),
      new Cell(5, 3)
    );
    neighbourhood(CENTRE, 1, candidates.toArray(Cell[]::new));
    final NearbyCellPicker picker = picker(cell -> true);
    final Map<Cell, Integer> counts = new HashMap<>();
    final int draws = 10_000;
    for (int i = 0; i < draws; i++) {
      counts.merge(picker.apply(null, null).orElse(null), 1, Integer::sum);
    }

    assertThat(counts).containsOnlyKeys(candidates);
    counts
      .values()
      .forEach(count ->
        assertThat((double) count / draws).isCloseTo(0.25, within(0.02))
      );
  }

  @Test
  void growsTheRadiusUntilACellPassesThePredicate() {
    final Cell near = new Cell(5, 2);
    final Cell far = new Cell(2, 2);
    neighbourhood(CENTRE, 1, near);
    neighbourhood(CENTRE, 2, near, far);
    neighbourhood(CENTRE, 3, near, far, new Cell(1, 2));

    assertThat(picker(far::equals).apply(null, null).orElse(null)).isEqualTo(
      far
    );
    assertThat(searched).containsExactly(entry(CENTRE, 1), entry(CENTRE, 2));
  }

  @Test
  void testsOnlyTheCellsAddedByEachLargerNeighbourhood() {
    final Cell near = new Cell(5, 2);
    final Cell far = new Cell(2, 2);
    neighbourhood(CENTRE, 1, near);
    neighbourhood(CENTRE, 2, near, far);
    final List<Cell> tested = new ArrayList<>();

    picker(cell -> tested.add(cell) && cell.equals(far)).apply(null, null);

    assertThat(tested).containsExactly(near, far);
  }

  @Test
  void picksAtRandomAmongThePassingCellsOfALargerNeighbourhood() {
    final Cell near = new Cell(5, 2);
    final Cell farWest = new Cell(2, 2);
    final Cell farNorth = new Cell(4, 0);
    neighbourhood(CENTRE, 1, near);
    neighbourhood(CENTRE, 2, near, farWest, farNorth);
    final NearbyCellPicker picker = picker(cell -> !cell.equals(near));
    final Set<Cell> picked = new HashSet<>();
    for (int i = 0; i < 100; i++) {
      picked.add(picker.apply(null, null).orElse(null));
    }

    assertThat(picked).containsExactlyInAnyOrder(farWest, farNorth);
  }

  @Test
  void givesNoOptionWhenNoCellPassesThePredicateWithinTheWholeGrid() {
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(CENTRE, 6, new Cell(5, 2), new Cell(0, 0));

    assertThat(
      picker(cell -> false)
        .apply(null, null)
        .orElse(null)
    ).isNull();
    assertThat(searched).containsExactly(
      entry(CENTRE, 1),
      entry(CENTRE, 2),
      entry(CENTRE, 3),
      entry(CENTRE, 4),
      entry(CENTRE, 5),
      entry(CENTRE, 6)
    );
  }

  @Test
  void findsACellAtTheMaximumWidening() {
    neighbourhood(CENTRE, 3, new Cell(1, 2));

    assertThat(
      picker(cell -> true, 1, 2)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(1, 2));
  }

  @Test
  void stopsWideningAfterTheMaximumWidening() {
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(CENTRE, 4, new Cell(0, 2));

    assertThat(
      picker(cell -> true, 1, 2)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(5, 2));
    assertThat(
      picker(cell -> false, 1, 2)
        .apply(null, null)
        .orElse(null)
    ).isNull();
    assertThat(searched).containsExactly(
      entry(CENTRE, 1),
      entry(CENTRE, 1),
      entry(CENTRE, 2),
      entry(CENTRE, 3)
    );
  }

  @Test
  void searchesOnlyTheInitialNeighbourhoodWithoutWidening() {
    neighbourhood(CENTRE, 2, new Cell(2, 2));

    assertThat(
      picker(cell -> true, 1, 0)
        .apply(null, null)
        .orElse(null)
    ).isNull();
    assertThat(searched).containsExactly(entry(CENTRE, 1));
  }

  @Test
  void doesNotOverflowWithAnUnboundedWidening() {
    neighbourhood(CENTRE, 4, new Cell(0, 0));

    assertThat(
      picker(cell -> true, 1, Integer.MAX_VALUE)
        .apply(null, null)
        .orElse(null)
    ).isEqualTo(new Cell(0, 0));
  }

  @Test
  void readsCentreOnceWhileWideningAndRadiusAfreshForEachPick() {
    final AtomicInteger centres = new AtomicInteger();
    final AtomicInteger radius = new AtomicInteger(1);
    neighbourhood(CENTRE, 2, new Cell(2, 2));
    final NearbyCellPicker picker = new NearbyCellPicker(
      pathFinder,
      cell -> true,
      () -> radius.get(),
      () -> 1,
      () -> {
        centres.incrementAndGet();
        return Optional.of(CENTRE);
      },
      rng
    );
    assertThat(picker.apply(null, null)).contains(new Cell(2, 2));
    assertThat(centres).hasValue(1);
    assertThat(searched).containsExactly(entry(CENTRE, 1), entry(CENTRE, 2));
    searched.clear();
    radius.set(2);
    assertThat(picker.apply(null, null)).contains(new Cell(2, 2));
    assertThat(centres).hasValue(2);
    assertThat(searched).containsExactly(entry(CENTRE, 2));
  }

  @Test
  void aRadiusBeyondTheGridStillSearchesItsInitialNeighbourhood() {
    neighbourhood(CENTRE, 10, new Cell(0, 0));
    assertThat(
      picker(cell -> true, 10, Integer.MAX_VALUE).apply(null, null)
    ).contains(new Cell(0, 0));
    assertThat(searched).containsExactly(entry(CENTRE, 10));
  }

  @Test
  void rejectsANegativeSearchRadius() {
    final NearbyCellPicker picker = picker(_ -> true, -1, 0);

    assertThatIllegalArgumentException().isThrownBy(() ->
      picker.apply(null, null)
    );
  }

  @Test
  void rejectsANegativeMaximumWidening() {
    final NearbyCellPicker picker = picker(_ -> true, 1, -1);

    assertThatIllegalArgumentException().isThrownBy(() ->
      picker.apply(null, null)
    );
  }

  @Test
  void readsTheMaximumWideningOnEachPick() {
    neighbourhood(CENTRE, 1, new Cell(5, 2));
    neighbourhood(CENTRE, 3, new Cell(1, 2));
    final AtomicInteger maximumWidening = new AtomicInteger(0);
    final NearbyCellPicker picker = new NearbyCellPicker(
      pathFinder,
      cell -> cell.equals(new Cell(1, 2)),
      () -> 1,
      maximumWidening::get,
      () -> Optional.of(CENTRE),
      rng
    );

    final Optional<Cell> pickedBeforeWidening = picker.apply(null, null);
    maximumWidening.set(2);
    final Optional<Cell> pickedAfterWidening = picker.apply(null, null);

    assertThat(pickedBeforeWidening).isEmpty();
    assertThat(pickedAfterWidening).contains(new Cell(1, 2));
  }

  @Test
  void acceptsAZeroSearchRadiusAndZeroWidening() {
    final Cell cell = new Cell(3, 2);
    neighbourhood(CENTRE, 0, cell);

    final Optional<Cell> picked = picker(_ -> true, 0, 0).apply(null, null);

    assertThat(picked).contains(cell);
  }
}
