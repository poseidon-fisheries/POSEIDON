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

import static java.lang.Double.isNaN;
import static org.assertj.core.api.Assertions.*;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.allocators.FilteredAllocator;

class NormalisedDoubleGridFromAllocatorFactoryTest {

  @Test
  void normalisesToTargetTotalAndKeepsNaNs() {
    final ModelGrid modelGrid = ModelGrid.create(
      2,
      2,
      new Envelope(0, 2, 0, 2)
    );
    final NormalisedDoubleGridFromAllocatorFactory<Scope> factory =
      new NormalisedDoubleGridFromAllocatorFactory<>(
        globally(modelGrid),
        globally(
          new FilteredAllocator(
            cell -> 1.0,
            cell -> !(cell.getX() == 0 && cell.getY() == 0)
          )
        ),
        globally(12.0)
      );

    final BaseDoubleGrid grid = resolve(factory, Scope.GLOBAL_SCOPE).get();
    double sum = 0;
    int nanCount = 0;
    for (final Cell cell : modelGrid.getAllCells().toList()) {
      final double value = grid.getValue(cell);
      if (isNaN(value)) {
        nanCount++;
      } else {
        sum += value;
      }
    }

    assertThat(sum).isCloseTo(12.0, within(1e-9));
    assertThat(nanCount).isEqualTo(1);
    assertThat(grid.getValue(new Cell(1, 1))).isCloseTo(4.0, within(1e-9));
  }

  @Test
  void rejectsNegativeAllocatorValues() {
    final ModelGrid modelGrid = ModelGrid.create(
      2,
      2,
      new Envelope(0, 2, 0, 2)
    );
    final NormalisedDoubleGridFromAllocatorFactory<Scope> factory =
      new NormalisedDoubleGridFromAllocatorFactory<>(
        globally(modelGrid),
        globally(cell -> cell.getX() == 1 ? -1.0 : 1.0),
        globally(4.0)
      );

    assertThatThrownBy(() ->
      resolve(factory, Scope.GLOBAL_SCOPE).get()
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsATotalValueThatIsNotPositive() {
    final ModelGrid modelGrid = ModelGrid.create(
      2,
      2,
      new Envelope(0, 2, 0, 2)
    );
    final NormalisedDoubleGridFromAllocatorFactory<Scope> factory =
      new NormalisedDoubleGridFromAllocatorFactory<>(
        globally(modelGrid),
        globally(cell -> 1.0),
        globally(0.0)
      );

    assertThatThrownBy(() -> resolve(factory, Scope.GLOBAL_SCOPE).get())
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Total value");
  }

  @Test
  void rejectsAllocatedValuesThatDoNotSumToAPositiveNumber() {
    final ModelGrid modelGrid = ModelGrid.create(
      2,
      2,
      new Envelope(0, 2, 0, 2)
    );
    final NormalisedDoubleGridFromAllocatorFactory<Scope> factory =
      new NormalisedDoubleGridFromAllocatorFactory<>(
        globally(modelGrid),
        globally(cell -> 0.0),
        globally(4.0)
      );

    assertThatThrownBy(() -> resolve(factory, Scope.GLOBAL_SCOPE).get())
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Sum of values");
  }
}
