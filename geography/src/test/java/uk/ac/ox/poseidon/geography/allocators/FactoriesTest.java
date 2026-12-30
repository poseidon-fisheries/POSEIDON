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

package uk.ac.ox.poseidon.geography.allocators;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.geography.allocators.Factories.filteredAllocator;
import static uk.ac.ox.poseidon.geography.allocators.Factories.uniformAllocator;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.Cell;

final class FactoriesTest {

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
    .build()
    .startNewSimulation();
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );

  private final Cell cell = new Cell(1, 2);

  @Test
  void uniformAllocatorFromAConstantGivesThatValueEverywhere() {
    final Allocator allocator = resolve(
      uniformAllocator(2.5),
      simulationScope
    ).get();

    assertThat(allocator.applyAsDouble(cell)).isEqualTo(2.5);
    assertThat(allocator.applyAsDouble(new Cell(0, 0))).isEqualTo(2.5);
  }

  @Test
  void uniformAllocatorFromAReporterFactoryGivesThatValueEverywhere() {
    final Allocator allocator = resolve(
      uniformAllocator(constant(4.0)),
      simulationScope
    ).get();

    assertThat(allocator.applyAsDouble(cell)).isEqualTo(4.0);
  }

  @Test
  void filteredAllocatorGivesNaNWhereThePredicateFails() {
    final Reporter<Void, Cell, Boolean> predicate = (ignored, c) ->
      c.getX() == 1;
    final Allocator allocator = resolve(
      filteredAllocator(uniformAllocator(3.0), globalReporter(predicate)),
      simulationScope
    ).get();

    assertThat(allocator.applyAsDouble(cell)).isEqualTo(3.0);
    assertThat(allocator.applyAsDouble(new Cell(0, 2))).isNaN();
  }
}
