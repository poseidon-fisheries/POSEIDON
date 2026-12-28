/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import static com.google.common.base.Preconditions.checkArgument;
import static java.lang.Math.abs;
import static java.lang.Math.ceil;
import static java.lang.Math.floor;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static lombok.AccessLevel.PACKAGE;

import ec.util.MersenneTwisterFast;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * Picks, for a located agent, a random eligible cell near a search
 * point that the {@link RouteFinder} has a route to from the agent's current
 * position. The search point is the centre of the cell given by
 * {@code searchCentrePicker}, or the agent's current position when no picker is
 * given or it gives nothing.
 * <p>
 * A cell is within a radius when its centre is at most that many cells away
 * across and up or down; the cell whose centre is exactly the search point is
 * left out. Candidates are drawn at random, and the route is checked before the
 * eligibility criterion because eligibility tests often ask for travel times.
 * When nothing qualifies, the radius grows one cell at a time by at most
 * {@code maximumWidening} cells, stopping at the grid's larger dimension.
 */
@RequiredArgsConstructor(access = PACKAGE)
public class NearbyCellPicker implements Picker<Cell> {

  private final Supplier<Double2D> agentPosition;
  private final RouteFinder routeFinder;
  private final Function<? super Cell, Boolean> optionEligibilityCriterion;
  private final Supplier<Integer> searchRadiusSupplier;
  private final Supplier<Integer> maximumWidening;
  private final Picker<Cell> searchCentrePicker;
  private final MersenneTwisterFast rng;

  /**
   * @return a uniformly random eligible cell reachable from the agent's
   *         position within the smallest searched neighbourhood that has any,
   *         or empty if none qualify within the largest neighbourhood searched
   */
  @Override
  public Optional<Cell> pick() {
    final Double2D currentPosition = agentPosition.get();
    final Double2D searchCentre =
      searchCentrePicker == null
        ? currentPosition
        : searchCentrePicker.pick().map(Cell::getPoint).orElse(currentPosition);
    return pickAround(currentPosition, searchCentre);
  }

  private Optional<Cell> pickAround(
    final Double2D agentPosition,
    final Double2D searchCentre
  ) {
    final int initialSearchRadius = searchRadiusSupplier.get();
    final int widening = maximumWidening.get();
    checkArgument(
      initialSearchRadius >= 0,
      "searchRadius must not be negative."
    );
    checkArgument(widening >= 0, "maximumWidening must not be negative.");
    final ModelGrid modelGrid = routeFinder.getModelGrid();
    final int gridExtent = max(
      modelGrid.getGridWidth(),
      modelGrid.getGridHeight()
    );
    final int maximumSearchRadius =
      initialSearchRadius +
      min(widening, max(0, gridExtent - initialSearchRadius));
    return IntStream.rangeClosed(initialSearchRadius, maximumSearchRadius)
      .mapToObj(searchRadius ->
        pickWithin(
          agentPosition,
          searchCentre,
          modelGrid,
          searchRadius,
          searchRadius == initialSearchRadius
        )
      )
      .flatMap(Optional::stream)
      .findFirst();
  }

  private Optional<Cell> pickWithin(
    final Double2D agentPosition,
    final Double2D searchCentre,
    final ModelGrid modelGrid,
    final int searchRadius,
    final boolean includeInnerCells
  ) {
    final List<Cell> candidates = candidatesWithin(
      modelGrid,
      searchCentre,
      searchRadius,
      includeInnerCells
    );
    return RandomPicker.pickFrom(
      candidates,
      cell ->
        routeFinder.findRoute(agentPosition, cell.getPoint()).isPresent() &&
        optionEligibilityCriterion.apply(cell),
      rng
    );
  }

  private static List<Cell> candidatesWithin(
    final ModelGrid modelGrid,
    final Double2D searchCentre,
    final int searchRadius,
    final boolean includeInnerCells
  ) {
    final int minX = max(0, (int) ceil(searchCentre.x - searchRadius - 0.5));
    final int maxX = min(
      modelGrid.getGridWidth() - 1,
      (int) floor(searchCentre.x + searchRadius - 0.5)
    );
    final int minY = max(0, (int) ceil(searchCentre.y - searchRadius - 0.5));
    final int maxY = min(
      modelGrid.getGridHeight() - 1,
      (int) floor(searchCentre.y + searchRadius - 0.5)
    );
    final int previousRadius = searchRadius - 1;
    final List<Cell> candidates = new ArrayList<>();
    for (int x = minX; x <= maxX; x++) {
      final double dx = abs(x + 0.5 - searchCentre.x);
      for (int y = minY; y <= maxY; y++) {
        final double dy = abs(y + 0.5 - searchCentre.y);
        final double offsetInCells = max(dx, dy);
        final boolean isExcludedCentre = dx == 0.0 && dy == 0.0;
        if (
          !isExcludedCentre &&
          offsetInCells <= searchRadius &&
          (includeInnerCells || offsetInCells > previousRadius)
        ) {
          candidates.add(new Cell(x, y));
        }
      }
    }
    return candidates;
  }
}
