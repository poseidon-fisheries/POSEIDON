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

package uk.ac.ox.poseidon.biology.biomass;

import static dev.hegel.Generators.booleans;
import static dev.hegel.Generators.doubles;
import static dev.hegel.Generators.integers;
import static dev.hegel.Generators.just;
import static dev.hegel.Generators.lists;
import static dev.hegel.Generators.longs;
import static dev.hegel.Generators.oneOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Offset.offset;

import dev.hegel.HegelTest;
import dev.hegel.TestCase;
import ec.util.MersenneTwisterFast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.BaseDoubleGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class BiomassDiffuserPropertyTest {

  private static final Species COD = new Species("COD", null, "Cod");
  private static final int MAX_GRID_SIDE = 4;
  private static final double MAX_BIOMASS_IN_KG = 1000.0;
  private static final double ACTIVE_CELL_PROBABILITY = 0.7;
  private static final double RELATIVE_TOLERANCE = 1e-9;

  private static double roundingTolerance(final double magnitude) {
    return RELATIVE_TOLERANCE * (1.0 + magnitude);
  }

  private static void checkDiffusionStep(
    final int width,
    final int height,
    final List<Double> cellBiomassesInKg,
    final List<Double> cellCarryingCapacitiesInKg,
    final List<Boolean> cellActiveStates,
    final double differentialFractionToMove,
    final double movementFractionLimit,
    final long seed
  ) {
    final double[][] initialBiomassesInKg = new double[width][height];
    final double[][] carryingCapacitiesInKg = new double[width][height];
    final List<Cell> activeCells = new ArrayList<>();
    final Set<Cell> habitableCells = new HashSet<>();
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        final int flatIndex = x * height + y;
        final Cell cell = new Cell(x, y);
        initialBiomassesInKg[x][y] = cellBiomassesInKg.get(flatIndex);
        carryingCapacitiesInKg[x][y] = cellCarryingCapacitiesInKg.get(
          flatIndex
        );
        if (cellActiveStates.get(flatIndex)) {
          activeCells.add(cell);
          if (carryingCapacitiesInKg[x][y] > 0.0) {
            habitableCells.add(cell);
          }
        }
      }
    }
    final ModelGrid modelGrid = ModelGrid.create(
      width,
      height,
      new Envelope(0, width, 0, height)
    ).withActiveCells(activeCells);
    final BiomassGrid biomassGrid = new DefaultBiomassGrid(
      modelGrid,
      COD,
      initialBiomassesInKg
    );
    final CarryingCapacityGrid carryingCapacityGrid = new CarryingCapacityGrid(
      new BaseDoubleGrid(modelGrid, carryingCapacitiesInKg)
    );
    final double initialTotalBiomassInKg = biomassGrid.getSum();
    final double minimumInitialHabitableBiomassInKg = habitableCells
      .stream()
      .mapToDouble(cell -> initialBiomassesInKg[cell.getX()][cell.getY()])
      .min()
      .orElse(0.0);
    final double maximumInitialHabitableBiomassInKg = habitableCells
      .stream()
      .mapToDouble(cell -> initialBiomassesInKg[cell.getX()][cell.getY()])
      .max()
      .orElse(0.0);
    final BiomassDiffuser diffuser = new BiomassDiffuser(
      biomassGrid,
      carryingCapacityGrid,
      new SmoothBiomassDiffusionRule(
        differentialFractionToMove,
        movementFractionLimit
      ),
      new MersenneTwisterFast(seed)
    );

    diffuser.step(null);

    assertThat(biomassGrid.getSum()).isCloseTo(
      initialTotalBiomassInKg,
      offset(roundingTolerance(initialTotalBiomassInKg))
    );
    for (int x = 0; x < width; x++) {
      for (int y = 0; y < height; y++) {
        final Cell cell = new Cell(x, y);
        final double biomassBeforeInKg = initialBiomassesInKg[x][y];
        final double biomassAfterInKg = biomassGrid.getValue(cell);
        if (habitableCells.contains(cell)) {
          final double maxAllowedBiomassInKg = Math.max(
            biomassBeforeInKg,
            carryingCapacitiesInKg[x][y]
          );
          assertThat(biomassAfterInKg)
            .as("habitable cell %s after step", cell)
            .isNotNegative()
            .isLessThanOrEqualTo(
              maxAllowedBiomassInKg + roundingTolerance(maxAllowedBiomassInKg)
            )
            .isLessThanOrEqualTo(
              maximumInitialHabitableBiomassInKg +
                roundingTolerance(maximumInitialHabitableBiomassInKg)
            )
            .isGreaterThanOrEqualTo(
              minimumInitialHabitableBiomassInKg -
                roundingTolerance(minimumInitialHabitableBiomassInKg)
            );
        } else {
          assertThat(biomassAfterInKg)
            .as("uninhabitable cell %s after step", cell)
            .isEqualTo(biomassBeforeInKg);
        }
      }
    }
  }

  @HegelTest
  void diffusionConservesBiomassSpreadsBetweenHabitableCellsAndRespectsCapacity(
    final TestCase testCase
  ) {
    final int width = testCase.draw(
      integers().min(1).max(MAX_GRID_SIDE),
      "width"
    );
    final int height = testCase.draw(
      integers().min(1).max(MAX_GRID_SIDE),
      "height"
    );
    final int cellCount = width * height;
    final List<Double> cellBiomassesInKg = testCase.draw(
      lists(doubles().min(0.0).max(MAX_BIOMASS_IN_KG))
        .minSize(cellCount)
        .maxSize(cellCount),
      "cellBiomassesInKg"
    );
    final List<Double> cellCarryingCapacitiesInKg = testCase.draw(
      lists(oneOf(just(0.0), doubles().min(0.0).max(MAX_BIOMASS_IN_KG)))
        .minSize(cellCount)
        .maxSize(cellCount),
      "cellCarryingCapacitiesInKg"
    );
    final List<Boolean> cellActiveStates = testCase.draw(
      lists(booleans(ACTIVE_CELL_PROBABILITY))
        .minSize(cellCount)
        .maxSize(cellCount),
      "cellActiveStates"
    );
    final double differentialFractionToMove = testCase.draw(
      doubles().min(0.0).max(1.0),
      "differentialFractionToMove"
    );
    final double movementFractionLimit = testCase.draw(
      doubles().min(0.0).max(1.0),
      "movementFractionLimit"
    );
    final long seed = testCase.draw(longs(), "seed");

    checkDiffusionStep(
      width,
      height,
      cellBiomassesInKg,
      cellCarryingCapacitiesInKg,
      cellActiveStates,
      differentialFractionToMove,
      movementFractionLimit,
      seed
    );
  }
}
