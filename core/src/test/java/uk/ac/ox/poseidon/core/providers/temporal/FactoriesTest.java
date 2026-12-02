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

package uk.ac.ox.poseidon.core.providers.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dateOf;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dateTimeAfter;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dateTimeBefore;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dayOfWeek;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.dayOfWeekOf;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.durationBetween;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.nextOccurrenceAfter;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.startingDateTime;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.thisYear;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.timeOfDay;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.timeOfDayOf;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.today;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.yearOf;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.duration;
import static uk.ac.ox.poseidon.core.time.Factories.period;
import static uk.ac.ox.poseidon.core.time.Factories.time;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;

/**
 * Each entry point resolves to a value that reads the simulation's clock, or
 * does temporal arithmetic over one.
 */
class FactoriesTest {

  private static final LocalDateTime START = LocalDateTime.of(
    2000,
    1,
    1,
    0,
    0,
    0
  );
  private static final LocalDateTime REFERENCE = LocalDateTime.of(
    2025,
    6,
    1,
    7,
    0,
    0
  );
  private static final ReporterFactory<
    Scope,
    Object,
    Object,
    LocalDateTime
  > REFERENCE_FACTORY = constant(globally(REFERENCE));

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
    .build()
    .startNewSimulation(42);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);

  @Test
  void nowIsTheSimulationsClock() {
    assertThat(resolve(now(), scope).get().apply(null, null)).isEqualTo(START);
  }

  @Test
  void todayIsTheClockDate() {
    assertThat(resolve(today(), scope).get().apply(null, null)).isEqualTo(
      START.toLocalDate()
    );
  }

  @Test
  void timeOfDayIsTheClockTimeOfDay() {
    assertThat(resolve(timeOfDay(), scope).get().apply(null, null)).isEqualTo(
      START.toLocalTime()
    );
  }

  @Test
  void thisYearIsTheClockYear() {
    assertThat(resolve(thisYear(), scope).get().apply(null, null)).isEqualTo(
      START.getYear()
    );
  }

  @Test
  void dayOfWeekIsTheClockDayOfWeek() {
    assertThat(resolve(dayOfWeek(), scope).get().apply(null, null)).isEqualTo(
      START.getDayOfWeek()
    );
  }

  @Test
  void startingDateTimeIsWhereTheClockStarts() {
    assertThat(resolve(startingDateTime(), scope).get()).isEqualTo(START);
  }

  @Test
  void theClockIsTheSimulationsSchedule() {
    assertThat(resolve(clock(), scope).get()).isSameAs(
      simulation.getTemporalSchedule()
    );
  }

  @Test
  void theExtractorsTakeAnyDateTime() {
    assertThat(
      resolve(dateOf(REFERENCE_FACTORY), scope).get().apply(null, null)
    ).isEqualTo(REFERENCE.toLocalDate());
    assertThat(
      resolve(yearOf(REFERENCE_FACTORY), scope).get().apply(null, null)
    ).isEqualTo(2025);
    assertThat(
      resolve(timeOfDayOf(REFERENCE_FACTORY), scope).get().apply(null, null)
    ).isEqualTo(REFERENCE.toLocalTime());
    assertThat(
      resolve(dayOfWeekOf(REFERENCE_FACTORY), scope).get().apply(null, null)
    ).isEqualTo(REFERENCE.getDayOfWeek());
  }

  @Test
  void theNextOccurrenceAfterStartsFromTheGivenReference() {
    final LocalDateTime lateEvening = LocalDateTime.of(2025, 6, 1, 23, 0);

    assertThat(
      resolve(
        nextOccurrenceAfter(
          constant(globally(lateEvening)),
          time(6, 0, 0),
          time(22, 0, 0)
        ),
        scope
      )
        .get()
        .apply(null, null)
    ).isEqualTo(LocalDateTime.of(2025, 6, 2, 6, 0));
  }

  @Test
  void durationBetweenIsTheTimeFromTheStartToTheEnd() {
    assertThat(
      resolve(durationBetween(now(), REFERENCE_FACTORY), scope)
        .get()
        .apply(null, null)
    ).isEqualTo(Duration.between(START, REFERENCE));
  }

  @Test
  void dateTimeAfterAddsAReporterFactory() {
    assertThat(
      resolve(
        dateTimeAfter(
          REFERENCE_FACTORY,
          constant(globally(Duration.ofHours(2)))
        ),
        scope
      )
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.plusHours(2));
  }

  @Test
  void dateTimeAfterAddsAConstantDuration() {
    assertThat(
      resolve(dateTimeAfter(REFERENCE_FACTORY, duration(0, 2, 0, 0)), scope)
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.plusHours(2));
  }

  @Test
  void dateTimeAfterAddsAConstantPeriod() {
    assertThat(
      resolve(dateTimeAfter(REFERENCE_FACTORY, period("P1M")), scope)
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.plusMonths(1));
  }

  @Test
  void dateTimeAfterAddsAnAmountReadFromTheInputToAFixedReference() {
    final ReporterFactory<Scope, Object, Integer, Duration> travelHours =
      globalReporter((_, hours) -> Duration.ofHours(hours));
    final var arrival = resolve(
      dateTimeAfter(REFERENCE_FACTORY, travelHours),
      scope
    ).get();
    assertThat(arrival.apply(null, 2)).isEqualTo(REFERENCE.plusHours(2));
    assertThat(arrival.apply(null, 5)).isEqualTo(REFERENCE.plusHours(5));
  }

  @Test
  void dateTimeAfterAddsAnAmountReadFromTheInputToAReferenceReadFromIt() {
    final ReporterFactory<Scope, Object, Integer, LocalDateTime> stop =
      globalReporter((_, hours) -> REFERENCE.plusHours(hours));
    final ReporterFactory<Scope, Object, Integer, Duration> leg =
      globalReporter((_, hours) -> Duration.ofMinutes(hours));
    assertThat(
      resolve(dateTimeAfter(stop, leg), scope).get().apply(null, 3)
    ).isEqualTo(REFERENCE.plusHours(3).plusMinutes(3));
  }

  @Test
  void dateTimeBeforeSubtractsAReporterFactory() {
    assertThat(
      resolve(
        dateTimeBefore(
          REFERENCE_FACTORY,
          constant(globally(Duration.ofHours(2)))
        ),
        scope
      )
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.minusHours(2));
  }

  @Test
  void dateTimeBeforeSubtractsAConstantDuration() {
    assertThat(
      resolve(dateTimeBefore(REFERENCE_FACTORY, duration(0, 2, 0, 0)), scope)
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.minusHours(2));
  }

  @Test
  void dateTimeBeforeSubtractsAConstantPeriod() {
    assertThat(
      resolve(dateTimeBefore(REFERENCE_FACTORY, period("P1M")), scope)
        .get()
        .apply(null, null)
    ).isEqualTo(REFERENCE.minusMonths(1));
  }
}
