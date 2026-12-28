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

package uk.ac.ox.poseidon.core.predicates.comparable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class BetweenTest {

  @Test
  void inclusiveBoundsIncludeEndpoints() {
    final Between<Object, Double> between = new Between<>(
      (context, _) -> 0.0,
      (context, _) -> 10.0,
      true,
      true
    );

    assertThat(between.apply(null, 0.0)).isTrue();
    assertThat(between.apply(null, 5.0)).isTrue();
    assertThat(between.apply(null, 10.0)).isTrue();
    assertThat(between.apply(null, -0.1)).isFalse();
    assertThat(between.apply(null, 10.1)).isFalse();
  }

  @Test
  void exclusiveMinimumExcludesLowerEndpointOnly() {
    final Between<Object, Double> between = new Between<>(
      (context, _) -> 0.0,
      (context, _) -> 10.0,
      false,
      true
    );

    assertThat(between.apply(null, 0.0)).isFalse();
    assertThat(between.apply(null, 5.0)).isTrue();
    assertThat(between.apply(null, 10.0)).isTrue();
  }

  @Test
  void exclusiveMaximumExcludesUpperEndpointOnly() {
    final Between<Object, Double> between = new Between<>(
      (context, _) -> 0.0,
      (context, _) -> 10.0,
      true,
      false
    );

    assertThat(between.apply(null, 0.0)).isTrue();
    assertThat(between.apply(null, 5.0)).isTrue();
    assertThat(between.apply(null, 10.0)).isFalse();
  }

  @Test
  void exclusiveBothBoundsExcludeBothEndpoints() {
    final Between<Object, Double> between = new Between<>(
      (context, _) -> 0.0,
      (context, _) -> 10.0,
      false,
      false
    );

    assertThat(between.apply(null, 0.0)).isFalse();
    assertThat(between.apply(null, 5.0)).isTrue();
    assertThat(between.apply(null, 10.0)).isFalse();
  }

  @Test
  void rejectsNaNAndNullOnValueAndBothLimits() {
    final Between<Object, Double> fixedBounds = new Between<>(
      (context, _) -> 30.0,
      (context, _) -> 800.0,
      true,
      true
    );
    final Between<Object, Double> nanMinimum = new Between<>(
      (context, _) -> Double.NaN,
      (context, _) -> 800.0,
      true,
      true
    );
    final Between<Object, Double> nullMinimum = new Between<>(
      (context, _) -> null,
      (context, _) -> 800.0,
      true,
      true
    );
    final Between<Object, Double> nanMaximum = new Between<>(
      (context, _) -> 30.0,
      (context, _) -> Double.NaN,
      true,
      true
    );
    final Between<Object, Double> nullMaximum = new Between<>(
      (context, _) -> 30.0,
      (context, _) -> null,
      true,
      true
    );
    final Between<Object, Double> bothLimitsNaN = new Between<>(
      (context, _) -> Double.NaN,
      (context, _) -> Double.NaN,
      true,
      true
    );
    final Between<Object, Double> bothLimitsNull = new Between<>(
      (context, _) -> null,
      (context, _) -> null,
      true,
      true
    );

    assertThatIllegalArgumentException()
      .isThrownBy(() -> fixedBounds.apply(null, Double.NaN))
      .withMessage(
        "between can't test a missing value (NaN) against 30.0 and 800.0." +
          " A rule that can meet missing values must exclude them first."
      );
    assertThatIllegalArgumentException()
      .isThrownBy(() -> fixedBounds.apply(null, null))
      .withMessage(
        "between can't test a missing value (null) against 30.0 and 800.0." +
          " A rule that can meet missing values must exclude them first."
      );
    assertThatIllegalArgumentException()
      .isThrownBy(() -> nanMinimum.apply(null, 50.0))
      .withMessage("between can't test 50.0 against a missing minimum (NaN).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> nullMinimum.apply(null, 50.0))
      .withMessage("between can't test 50.0 against a missing minimum (null).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> nanMaximum.apply(null, 10.0))
      .withMessage("between can't test 10.0 against a missing maximum (NaN).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> nullMaximum.apply(null, 10.0))
      .withMessage("between can't test 10.0 against a missing maximum (null).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bothLimitsNaN.apply(null, 50.0))
      .withMessage("between can't test 50.0 against a missing minimum (NaN).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bothLimitsNull.apply(null, 50.0))
      .withMessage("between can't test 50.0 against a missing minimum (null).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bothLimitsNaN.apply(null, Double.NaN))
      .withMessage(
        "between can't test a missing value (NaN) against NaN and NaN." +
          " A rule that can meet missing values must exclude them first."
      );
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bothLimitsNull.apply(null, null))
      .withMessage(
        "between can't test a missing value (null) against null and null." +
          " A rule that can meet missing values must exclude them first."
      );
  }

  @Test
  void acceptsInfinities() {
    final Between<Object, Double> unboundedBetween = new Between<>(
      (context, _) -> Double.NEGATIVE_INFINITY,
      (context, _) -> Double.POSITIVE_INFINITY,
      true,
      true
    );

    assertThat(unboundedBetween.apply(null, 0.0)).isTrue();
    assertThat(unboundedBetween.apply(null, Double.NEGATIVE_INFINITY)).isTrue();
    assertThat(unboundedBetween.apply(null, Double.POSITIVE_INFINITY)).isTrue();
  }
}
