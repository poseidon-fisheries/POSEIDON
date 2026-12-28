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

package uk.ac.ox.poseidon.core.utils;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.Factories.intervalLabel;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.functions.IntervalLabelFactory;

/**
 * The label of the interval a number falls in, the number being read from the
 * input or the context. Each interval runs from its
 * lower bound up to the next one.
 */
class IntervalLabelFactoryTest {

  /** The input, a number, as the number to place. */
  private final ReporterFactory<Object, Double, Double> number = globalReporter(
    (context, n) -> n
  );

  /** The length of the context, a string, as the number to place. */
  private final ReporterFactory<String, Object, Double> contextLength =
    globalReporter((context, _) -> (double) context.length());

  private Reporter<Object, Double, String> threeIntervals() {
    return resolve(
      intervalLabel(
        number,
        entry("VL0006", 0.0),
        entry("VL0612", 6.0),
        entry("VL12XX", 12.0)
      ),
      GLOBAL_SCOPE
    ).get();
  }

  @Test
  void aNumberAtABoundTakesThatIntervalsLabel() {
    final var label = threeIntervals();

    assertThat(label.apply(null, 0.0)).isEqualTo("VL0006");
    assertThat(label.apply(null, 6.0)).isEqualTo("VL0612");
    assertThat(label.apply(null, 12.0)).isEqualTo("VL12XX");
  }

  @Test
  void aNumberJustBelowABoundTakesThePreviousIntervalsLabel() {
    final var label = threeIntervals();

    assertThat(label.apply(null, Math.nextDown(6.0))).isEqualTo("VL0006");
    assertThat(label.apply(null, Math.nextDown(12.0))).isEqualTo("VL0612");
  }

  @Test
  void theLastIntervalIsOpenAbove() {
    assertThat(threeIntervals().apply(null, 1e9)).isEqualTo("VL12XX");
    assertThat(
      threeIntervals().apply(null, Double.POSITIVE_INFINITY)
    ).isEqualTo("VL12XX");
  }

  @Test
  void aNumberBelowTheFirstBoundHasNoLabel() {
    final var label = threeIntervals();

    assertThat(label.apply(null, Math.nextDown(0.0))).isNull();
    assertThat(label.apply(null, -1.0)).isNull();
  }

  @Test
  void aNegativeZeroIsAtABoundOfZero() {
    assertThat(threeIntervals().apply(null, -0.0)).isEqualTo("VL0006");
  }

  @Test
  void rejectsNaNAndNull() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> threeIntervals().apply(null, Double.NaN))
      .withMessage("intervalLabel can't label a missing value (NaN).");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> threeIntervals().apply(null, null))
      .withMessage("intervalLabel can't label a missing value (null).");
  }

  @Test
  void aFirstBoundOfMinusInfinityLabelsEveryNumberBelow() {
    final Reporter<Object, Double, String> label = resolve(
      intervalLabel(
        number,
        entry("low", Double.NEGATIVE_INFINITY),
        entry("high", 0.0)
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(label.apply(null, -1e300)).isEqualTo("low");
    assertThat(label.apply(null, Double.NEGATIVE_INFINITY)).isEqualTo("low");
    assertThat(label.apply(null, 0.0)).isEqualTo("high");
  }

  @Test
  void theOrderTheIntervalsAreWrittenInDoesNotMatter() {
    final Reporter<Object, Double, String> label = resolve(
      intervalLabel(
        number,
        entry("VL12XX", 12.0),
        entry("VL0006", 0.0),
        entry("VL0612", 6.0)
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(label.apply(null, 7.0)).isEqualTo("VL0612");
    assertThat(label.apply(null, 13.0)).isEqualTo("VL12XX");
    assertThat(label.apply(null, 1.0)).isEqualTo("VL0006");
  }

  @Test
  void labelsTheNumberReadFromTheContext() {
    final Reporter<String, Object, String> label = resolve(
      intervalLabel(contextLength, entry("short", 0.0), entry("long", 3.0)),
      GLOBAL_SCOPE
    ).get();

    assertThat(label.apply("ab", null)).isEqualTo("short");
    assertThat(label.apply("abc", null)).isEqualTo("long");
  }

  @Test
  void noIntervalsIsRejected() {
    assertThatThrownBy(() ->
      resolve(
        IntervalLabelFactory.<Object, Double>builder().number(number).build(),
        GLOBAL_SCOPE
      ).get()
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aNaNBoundIsRejected() {
    assertThatThrownBy(() ->
      resolve(intervalLabel(number, entry("x", Double.NaN)), GLOBAL_SCOPE).get()
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aRepeatedBoundIsRejected() {
    assertThatThrownBy(() ->
      resolve(
        intervalLabel(number, entry("x", 1.0), entry("y", 1.0)),
        GLOBAL_SCOPE
      ).get()
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aRepeatedLabelIsRejected() {
    assertThatThrownBy(() ->
      intervalLabel(number, entry("a", 0.0), entry("a", 1.0))
    ).isInstanceOf(IllegalArgumentException.class);
  }
}
