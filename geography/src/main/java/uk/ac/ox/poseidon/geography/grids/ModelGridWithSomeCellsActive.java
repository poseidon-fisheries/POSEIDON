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

package uk.ac.ox.poseidon.geography.grids;

import static com.google.common.collect.ImmutableSet.toImmutableSet;

import com.google.common.collect.ImmutableSet;
import java.util.Arrays;
import java.util.function.Predicate;
import lombok.Getter;
import lombok.ToString;
import uk.ac.ox.poseidon.geography.Envelope;

/**
 * An {@link AbstractModelGrid} where only a fixed subset of cells is active.
 * Built via {@link ModelGrid#withActiveCells}.
 */
class ModelGridWithSomeCellsActive extends AbstractModelGrid {

  // Using ImmutableSet here as it should provide fast lookup _and_ iteration
  @ToString.Exclude
  @Getter
  private final ImmutableSet<Cell> activeCells;

  ModelGridWithSomeCellsActive(
    final int gridWidth,
    final int gridHeight,
    final Envelope envelope,
    final Predicate<Cell> activeCellCriterion
  ) {
    this(
      gridWidth,
      gridHeight,
      envelope,
      makeAllCellsArray(gridWidth, gridHeight),
      activeCellCriterion
    );
  }

  private ModelGridWithSomeCellsActive(
    final int gridWidth,
    final int gridHeight,
    final Envelope envelope,
    final Cell[] allCells,
    final Predicate<Cell> activeCellCriterion
  ) {
    this(
      gridWidth,
      gridHeight,
      envelope,
      allCells,
      Arrays.stream(allCells)
        .filter(activeCellCriterion)
        .collect(toImmutableSet())
    );
  }

  private ModelGridWithSomeCellsActive(
    final int gridWidth,
    final int gridHeight,
    final Envelope envelope,
    final Cell[] allCells,
    final ImmutableSet<Cell> activeCells
  ) {
    super(gridWidth, gridHeight, envelope, allCells);
    this.activeCells = activeCells;
  }

  @Override
  public boolean isActive(final Cell cell) {
    return activeCells.contains(cell);
  }
}
