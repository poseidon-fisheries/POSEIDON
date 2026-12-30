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
import static uk.ac.ox.poseidon.io.tables.Factories.monthDayFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.stringFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;
import static uk.ac.ox.poseidon.io.tables.Factories.tableLookup;

import java.time.LocalDate;
import java.time.MonthDay;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

final class MonthDayFromRowTest {

  @Test
  void looksUpAMonthDayFromText() {
    final var lookup = tableLookup(
      globalReporter((Void context, String gear) -> gear),
      tableFromCsvString("gear,season_start\nsealer,--02-29\n"),
      stringFromRow("gear"),
      monthDayFromRow("season_start")
    );

    assertThat(
      resolve(lookup, GLOBAL_SCOPE).get().apply(null, "sealer")
    ).isEqualTo(MonthDay.of(2, 29));
  }

  @Test
  void namesTheColumnWhenItsValueIsMalformed() {
    final Table table = Table.create(
      StringColumn.create("season_start", "--04-31")
    );
    final var reader = resolve(
      monthDayFromRow("season_start"),
      GLOBAL_SCOPE
    ).get();

    assertThatThrownBy(() -> reader.apply(table.row(0)))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("season_start");
  }

  @Test
  void retainsTheColumnNameThroughYaml() {
    final var factory = monthDayFromRow("season_start");
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", factory)
      .build();

    final var loaded = new ScenarioLoader().load(
      new ScenarioWriter().write(scenario)
    );

    assertThat(
      loaded.component("reader", MonthDayFromRowFactory.class)
    ).isEqualTo(factory);
  }
}
