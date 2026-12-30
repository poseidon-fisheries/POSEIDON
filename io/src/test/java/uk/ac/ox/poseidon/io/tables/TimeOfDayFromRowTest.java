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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.io.tables.Factories.stringFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;
import static uk.ac.ox.poseidon.io.tables.Factories.tableLookup;
import static uk.ac.ox.poseidon.io.tables.Factories.timeOfDayFromRow;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.ColumnType;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

final class TimeOfDayFromRowTest {

  @Test
  void looksUpATimeFromAnInferredLocalTimeColumn() {
    final var table = tableFromCsvString("gear,start_time\nseiner,21:30:15\n");
    final var lookup = tableLookup(
      globalReporter((Void context, String gear) -> gear),
      table,
      stringFromRow("gear"),
      timeOfDayFromRow("start_time")
    );

    assertThat(
      resolve(table, GLOBAL_SCOPE).get().column("start_time").type()
    ).isEqualTo(ColumnType.LOCAL_TIME);
    assertThat(
      resolve(lookup, GLOBAL_SCOPE).get().apply(null, "seiner")
    ).isEqualTo(LocalTime.of(21, 30, 15));
  }

  @Test
  void readsATimeOfDayFromText() {
    final Table table = Table.create(
      StringColumn.create("start_time", "06:45")
    );
    final var reader = resolve(
      timeOfDayFromRow("start_time"),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(LocalTime.of(6, 45));
  }

  @Test
  void namesTheColumnWhenItsValueIsMalformed() {
    final Table table = Table.create(
      StringColumn.create("start_time", "25:00")
    );
    final var reader = resolve(
      timeOfDayFromRow("start_time"),
      GLOBAL_SCOPE
    ).get();

    assertThatThrownBy(() -> reader.apply(table.row(0)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("start_time");
  }

  @Test
  void namesTheColumnWhenItsValueHasAFractionalSecond() {
    final Table table = Table.create(
      StringColumn.create("start_time", "06:45:00.5")
    );
    final var reader = resolve(
      timeOfDayFromRow("start_time"),
      GLOBAL_SCOPE
    ).get();

    assertThatThrownBy(() -> reader.apply(table.row(0)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("start_time")
      .hasMessageContaining("fractional second");
  }

  @Test
  void retainsTheColumnNameThroughYaml() {
    final var factory = timeOfDayFromRow("start_time");
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", factory)
      .build();

    final var loaded = new ScenarioLoader().load(
      new ScenarioWriter().write(scenario)
    );

    assertThat(
      loaded.component("reader", TimeOfDayFromRowFactory.class)
    ).isEqualTo(factory);
  }
}
