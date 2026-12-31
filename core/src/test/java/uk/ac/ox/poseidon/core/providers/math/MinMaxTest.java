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

package uk.ac.ox.poseidon.core.providers.math;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;

class MinMaxTest {

  private static final Reporter<Integer, Integer, Integer> INT_SUM =
    Integer::sum;
  private static final Reporter<Integer, Integer, Integer> INT_PRODUCT =
    Math::multiplyExact;
  private static final Reporter<Double, Double, Double> DOUBLE_SUM =
    Double::sum;
  private static final Reporter<Double, Double, Double> DOUBLE_PRODUCT = (
    context,
    argument
  ) -> context * argument;

  @Test
  void readsBothIntegersFromTheSameInputForTheMaximum() {
    assertThat(new MaxInt<>(INT_SUM, INT_PRODUCT).apply(2, 3)).isEqualTo(6);
  }

  @Test
  void readsBothIntegersFromTheSameInputForTheMinimum() {
    assertThat(new MinInt<>(INT_SUM, INT_PRODUCT).apply(2, 3)).isEqualTo(5);
  }

  @Test
  void readsBothDoublesFromTheSameInputForTheMaximum() {
    assertThat(
      new MaxDouble<>(DOUBLE_SUM, DOUBLE_PRODUCT).apply(2.0, 3.0)
    ).isEqualTo(6.0);
  }

  @Test
  void readsBothDoublesFromTheSameInputForTheMinimum() {
    assertThat(
      new MinDouble<>(DOUBLE_SUM, DOUBLE_PRODUCT).apply(2.0, 3.0)
    ).isEqualTo(5.0);
  }
}
