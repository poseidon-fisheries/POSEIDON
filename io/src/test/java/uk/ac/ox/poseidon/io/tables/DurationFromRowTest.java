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

package uk.ac.ox.poseidon.io.tables;

import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.MINUTES;
import static java.time.temporal.ChronoUnit.MONTHS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.io.tables.Factories.durationFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.hoursFromRow;

import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.IntColumn;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

final class DurationFromRowTest {

  @Test
  void readsHoursFromAnIntegerColumn() {
    final Table table = Table.create(
      IntColumn.create("trip_limit_in_hours", 2, 3)
    );
    final var reader = resolve(
      hoursFromRow("trip_limit_in_hours"),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(Duration.ofHours(2));
  }

  @Test
  void roundsToTheNearestSecond() {
    final Table table = Table.create(
      DoubleColumn.create("set_duration_in_hours", 0.3333, 1.0001)
    );
    final var reader = resolve(
      hoursFromRow("set_duration_in_hours"),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(Duration.ofSeconds(1200));
    assertThat(reader.apply(table.row(1))).isEqualTo(Duration.ofHours(1));
  }

  @Test
  void readsDaysAsFixedTwentyFourHourPeriods() {
    final Table table = Table.create(
      DoubleColumn.create("duration_in_days", 1.5)
    );
    final var reader = resolve(
      durationFromRow("duration_in_days", DAYS),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(Duration.ofHours(36));
  }

  @Test
  void rejectsMonthsWhenBuildingTheFactory() {
    assertThatThrownBy(() ->
      DurationFromRowFactory.<Scope>builder()
        .columnName("duration_in_months")
        .timeUnit(MONTHS)
        .build()
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("MONTHS");
  }

  @Test
  void rejectsMonthsWhenLoadingYaml() {
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", durationFromRow("duration", MINUTES))
      .build();
    final String yaml = new ScenarioWriter()
      .write(scenario)
      .replace("timeUnit: MINUTES", "timeUnit: MONTHS");

    assertThatThrownBy(() ->
      new ScenarioLoader().load(yaml)
    ).hasStackTraceContaining("MONTHS");
  }

  @Test
  void retainsTheTimeUnitThroughYaml() {
    final var factory = durationFromRow("duration_in_minutes", MINUTES);
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", factory)
      .build();
    final var yaml = new ScenarioWriter().write(scenario);

    final var loaded = new ScenarioLoader().load(yaml);

    assertThat(
      loaded.component("reader", DurationFromRowFactory.class)
    ).isEqualTo(factory);
  }
}
