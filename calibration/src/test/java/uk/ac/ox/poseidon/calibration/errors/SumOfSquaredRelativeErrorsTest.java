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

package uk.ac.ox.poseidon.calibration.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SumOfSquaredRelativeErrorsTest {

  // Averaging each run's own error instead would give 0.25
  @Test
  void runsThatAverageToTheTargetHaveNoError() {
    final var objective = new SumOfSquaredRelativeErrors<>(Map.of("a", 2.0));

    assertThat(
      objective.applyAsDouble(List.of(Map.of("a", 1.0), Map.of("a", 3.0)))
    ).isZero();
  }

  @Test
  void eachErrorIsRelativeToItsOwnTarget() {
    final var objective = new SumOfSquaredRelativeErrors<>(
      ImmutableMap.of("small", 2.0, "large", 2000.0)
    );

    // Half of one target and one and a half times the other: 0.25 + 0.25
    assertThat(
      objective.applyAsDouble(List.of(Map.of("small", 1.0, "large", 3000.0)))
    ).isEqualTo(0.5);
  }

  @Test
  void valuesWithoutATargetDoNotCount() {
    final var objective = new SumOfSquaredRelativeErrors<>(Map.of("a", 2.0));

    assertThat(
      objective.applyAsDouble(List.of(Map.of("a", 2.0, "untargeted", 5.0)))
    ).isZero();
  }

  @Test
  void refusesTargetsNoErrorCanBeRelativeTo() {
    assertThatThrownBy(() ->
      new SumOfSquaredRelativeErrors<>(
        ImmutableMap.of("valid", 1.0, "zero", 0.0, "undefined", Double.NaN)
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("[zero, undefined]");
  }

  // With nothing to compare, every candidate would look perfect
  @Test
  void refusesToHaveNoTargets() {
    assertThatThrownBy(() ->
      new SumOfSquaredRelativeErrors<>(Map.of())
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void refusesARunWithoutAValueForATarget() {
    final var objective = new SumOfSquaredRelativeErrors<>(Map.of("a", 2.0));

    assertThatThrownBy(() ->
      objective.applyAsDouble(List.of(Map.of("a", 2.0), Map.of("b", 2.0)))
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("a");
  }

  @Test
  void refusesARunWhoseValueForATargetIsNotFinite() {
    final var objective = new SumOfSquaredRelativeErrors<>(Map.of("a", 2.0));

    assertThat(
      List.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
    ).allSatisfy(simulatedValue ->
      assertThatThrownBy(() ->
        objective.applyAsDouble(
          List.of(Map.of("a", 2.0), Map.of("a", simulatedValue))
        )
      )
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("target a")
        .hasMessageContaining(simulatedValue.toString())
    );
  }
}
