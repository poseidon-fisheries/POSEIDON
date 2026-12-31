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
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.comparable.Factories.between;
import static uk.ac.ox.poseidon.core.predicates.comparable.Factories.greaterThan;
import static uk.ac.ox.poseidon.core.predicates.comparable.Factories.lessThan;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.hours;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;

class FactoriesTest {

  private final ReporterFactory<Object, Object, Double> thresholdValue =
    globalReporter((context, _) -> 1.5);
  private final ReporterFactory<Object, Object, Double> minimum =
    globalReporter((context, _) -> 1.0);
  private final ReporterFactory<Object, Object, Double> maximum =
    globalReporter((context, _) -> 2.0);

  @Test
  void lessThanADoubleIsTrueBelowTheThreshold() {
    assertLessThan(resolve(lessThan(1.5), GLOBAL_SCOPE).get());
  }

  @Test
  void lessThanAConstantDurationIsTrueBelowTheThreshold() {
    final var predicate = resolve(lessThan(hours(2)), GLOBAL_SCOPE).get();

    assertThat(predicate.apply(null, Duration.ofHours(1))).isTrue();
    assertThat(predicate.apply(null, Duration.ofHours(2))).isFalse();
    assertThat(predicate.apply(null, Duration.ofHours(3))).isFalse();
  }

  @Test
  void lessThanAReporterFactoryIsTrueBelowTheThreshold() {
    assertLessThan(resolve(lessThan(thresholdValue), GLOBAL_SCOPE).get());
  }

  @Test
  void greaterThanADoubleIsTrueAboveTheThreshold() {
    assertGreaterThan(resolve(greaterThan(1.5), GLOBAL_SCOPE).get());
  }

  @Test
  void greaterThanAConstantDurationIsTrueAboveTheThreshold() {
    final var predicate = resolve(greaterThan(hours(2)), GLOBAL_SCOPE).get();

    assertThat(predicate.apply(null, Duration.ofHours(1))).isFalse();
    assertThat(predicate.apply(null, Duration.ofHours(2))).isFalse();
    assertThat(predicate.apply(null, Duration.ofHours(3))).isTrue();
  }

  @Test
  void greaterThanAReporterFactoryIsTrueAboveTheThreshold() {
    assertGreaterThan(resolve(greaterThan(thresholdValue), GLOBAL_SCOPE).get());
  }

  @Test
  void betweenTwoDoublesIncludesBothBounds() {
    final Reporter<
      Object,
      Comparable<Double>,
      Boolean
    > betweenOneAndTwoInclusive = resolve(
      between(1.0, 2.0),
      GLOBAL_SCOPE
    ).get();

    assertThat(betweenOneAndTwoInclusive.apply(null, 1.0)).isTrue();
    assertThat(betweenOneAndTwoInclusive.apply(null, 2.0)).isTrue();
    assertThat(betweenOneAndTwoInclusive.apply(null, 0.9)).isFalse();
    assertThat(betweenOneAndTwoInclusive.apply(null, 2.1)).isFalse();
  }

  @Test
  void betweenTwoDoublesCanExcludeItsBounds() {
    final Reporter<
      Object,
      Comparable<Double>,
      Boolean
    > betweenOneAndTwoExclusive = resolve(
      between(1.0, 2.0, false, false),
      GLOBAL_SCOPE
    ).get();

    assertThat(betweenOneAndTwoExclusive.apply(null, 1.0)).isFalse();
    assertThat(betweenOneAndTwoExclusive.apply(null, 2.0)).isFalse();
    assertThat(betweenOneAndTwoExclusive.apply(null, 1.5)).isTrue();
  }

  @Test
  void betweenTwoValueFactoriesIncludesBothBounds() {
    final Reporter<
      Object,
      Comparable<Double>,
      Boolean
    > betweenMinimumAndMaximumInclusive = resolve(
      between(minimum, maximum),
      GLOBAL_SCOPE
    ).get();

    assertThat(betweenMinimumAndMaximumInclusive.apply(null, 1.0)).isTrue();
    assertThat(betweenMinimumAndMaximumInclusive.apply(null, 2.0)).isTrue();
    assertThat(betweenMinimumAndMaximumInclusive.apply(null, 0.9)).isFalse();
    assertThat(betweenMinimumAndMaximumInclusive.apply(null, 2.1)).isFalse();
  }

  @Test
  void betweenTwoValueFactoriesCanExcludeItsBounds() {
    final Reporter<
      Object,
      Comparable<Double>,
      Boolean
    > betweenMinimumAndMaximumExclusive = resolve(
      between(minimum, maximum, false, false),
      GLOBAL_SCOPE
    ).get();

    assertThat(betweenMinimumAndMaximumExclusive.apply(null, 1.0)).isFalse();
    assertThat(betweenMinimumAndMaximumExclusive.apply(null, 2.0)).isFalse();
    assertThat(betweenMinimumAndMaximumExclusive.apply(null, 1.5)).isTrue();
  }

  private static void assertLessThan(
    final Reporter<Object, Comparable<Double>, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, 1.0)).isTrue();
    assertThat(predicate.apply(null, 1.5)).isFalse();
    assertThat(predicate.apply(null, 2.0)).isFalse();
  }

  private static void assertGreaterThan(
    final Reporter<Object, Comparable<Double>, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, 2.0)).isTrue();
    assertThat(predicate.apply(null, 1.5)).isFalse();
    assertThat(predicate.apply(null, 1.0)).isFalse();
  }
}
