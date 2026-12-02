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

package uk.ac.ox.poseidon.core.predicates.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.afterDate;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.afterDateTime;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.afterTime;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.dateIsBefore;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.dateTimeIsBefore;
import static uk.ac.ox.poseidon.core.predicates.temporal.Factories.timeIsBefore;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

class FactoriesTest {

  private static final LocalDate DATE = LocalDate.of(2025, 6, 15);
  private static final LocalTime TIME = LocalTime.NOON;
  private static final LocalDateTime DATE_TIME = LocalDateTime.of(
    2025,
    6,
    15,
    12,
    0
  );

  private final Factory<Scope, LocalDate> dateFactory = globally(DATE);
  private final Factory<Scope, LocalTime> timeFactory = globally(TIME);
  private final Factory<Scope, LocalDateTime> dateTimeFactory = globally(
    DATE_TIME
  );
  private final ReporterFactory<Scope, Object, Object, LocalDate> dateValue =
    globalReporter((context, _) -> DATE);
  private final ReporterFactory<Scope, Object, Object, LocalTime> timeValue =
    globalReporter((context, _) -> TIME);
  private final ReporterFactory<
    Scope,
    Object,
    Object,
    LocalDateTime
  > dateTimeValue = globalReporter((context, _) -> DATE_TIME);

  @Test
  void afterTimeFromAConstantFactoryIsTrueOnlyAfterTheReference() {
    assertAfterTime(resolve(afterTime(timeFactory), GLOBAL_SCOPE).get());
  }

  @Test
  void afterTimeFromAReporterFactoryIsTrueOnlyAfterTheReference() {
    assertAfterTime(resolve(afterTime(timeValue), GLOBAL_SCOPE).get());
  }

  @Test
  void afterDateFromAConstantFactoryIsTrueOnlyAfterTheReference() {
    assertAfterDate(resolve(afterDate(dateFactory), GLOBAL_SCOPE).get());
  }

  @Test
  void afterDateTimeFromAConstantFactoryIsTrueOnlyAfterTheReference() {
    assertAfterDateTime(
      resolve(afterDateTime(dateTimeFactory), GLOBAL_SCOPE).get()
    );
  }

  @Test
  void timeIsBeforeFromAConstantFactoryIsTrueOnlyBeforeTheReference() {
    assertTimeIsBefore(resolve(timeIsBefore(timeFactory), GLOBAL_SCOPE).get());
  }

  @Test
  void timeIsBeforeFromAReporterFactoryIsTrueOnlyBeforeTheReference() {
    assertTimeIsBefore(resolve(timeIsBefore(timeValue), GLOBAL_SCOPE).get());
  }

  @Test
  void dateIsBeforeFromAConstantFactoryIsTrueOnlyBeforeTheReference() {
    assertDateIsBefore(resolve(dateIsBefore(dateFactory), GLOBAL_SCOPE).get());
  }

  @Test
  void dateIsBeforeFromAReporterFactoryIsTrueOnlyBeforeTheReference() {
    assertDateIsBefore(resolve(dateIsBefore(dateValue), GLOBAL_SCOPE).get());
  }

  @Test
  void dateTimeIsBeforeFromAConstantFactoryIsTrueOnlyBeforeTheReference() {
    assertDateTimeIsBefore(
      resolve(dateTimeIsBefore(dateTimeFactory), GLOBAL_SCOPE).get()
    );
  }

  @Test
  void dateTimeIsBeforeFromAReporterFactoryIsTrueOnlyBeforeTheReference() {
    assertDateTimeIsBefore(
      resolve(dateTimeIsBefore(dateTimeValue), GLOBAL_SCOPE).get()
    );
  }

  private static void assertAfterTime(
    final Reporter<Object, Comparable<LocalTime>, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, TIME.plusSeconds(1))).isTrue();
    assertThat(predicate.apply(null, TIME)).isFalse();
  }

  private static void assertAfterDate(
    final Reporter<Object, LocalDate, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, DATE.plusDays(1))).isTrue();
    assertThat(predicate.apply(null, DATE)).isFalse();
  }

  private static void assertAfterDateTime(
    final Reporter<Object, LocalDateTime, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, DATE_TIME.plusSeconds(1))).isTrue();
    assertThat(predicate.apply(null, DATE_TIME)).isFalse();
  }

  private static void assertTimeIsBefore(
    final Reporter<Object, Comparable<LocalTime>, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, TIME.minusSeconds(1))).isTrue();
    assertThat(predicate.apply(null, TIME)).isFalse();
  }

  private static void assertDateIsBefore(
    final Reporter<Object, LocalDate, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, DATE.minusDays(1))).isTrue();
    assertThat(predicate.apply(null, DATE)).isFalse();
  }

  private static void assertDateTimeIsBefore(
    final Reporter<Object, LocalDateTime, Boolean> predicate
  ) {
    assertThat(predicate.apply(null, DATE_TIME.minusSeconds(1))).isTrue();
    assertThat(predicate.apply(null, DATE_TIME)).isFalse();
  }
}
