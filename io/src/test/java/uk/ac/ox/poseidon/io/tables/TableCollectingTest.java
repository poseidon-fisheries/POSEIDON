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
import static uk.ac.ox.poseidon.core.collectors.Factories.collect;
import static uk.ac.ox.poseidon.core.collectors.Factories.groupingBy;
import static uk.ac.ox.poseidon.core.collectors.Factories.mapping;
import static uk.ac.ox.poseidon.core.collectors.Factories.toSet;
import static uk.ac.ox.poseidon.io.tables.Factories.doubleFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.stringFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.IntColumn;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;

class TableCollectingTest {

  @Test
  void groupsTheRowsOfATableByKeyIntoTheValuesReadFromEachRow() {
    final var table = tableFromCsvString(
      "gear_code,habitat\nOTB,sand\nPS,rock\nOTB,mud\nOTB,sand\n"
    );

    final ImmutableMap<String, ImmutableSet<String>> result = resolve(
      collect(
        table,
        groupingBy(
          stringFromRow("gear_code"),
          mapping(stringFromRow("habitat"), toSet())
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly(
      Map.entry("OTB", ImmutableSet.of("sand", "mud")),
      Map.entry("PS", ImmutableSet.of("rock"))
    );
  }

  @Test
  void anEmptyTableGivesAnEmptyMap() {
    final var table = tableFromCsvString("gear_code,habitat\n");

    final var result = resolve(
      collect(
        table,
        groupingBy(
          stringFromRow("gear_code"),
          mapping(stringFromRow("habitat"), toSet())
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).isEmpty();
  }

  @Test
  void readsAColumnAsItsStringValue() {
    final Table table = Table.create(StringColumn.create("code", "OTB", "012"));
    final var reader = resolve(stringFromRow("code"), GLOBAL_SCOPE).get();

    assertThat(reader.apply(table.row(0))).isEqualTo("OTB");
    assertThat(reader.apply(table.row(1))).isEqualTo("012");
  }

  @Test
  void collectsValuesOfOtherReadersFromTheSameRows() {
    final var table = tableFromCsvString("key,value\nA,1.5\nB,2.5\nA,3.5\n");

    final ImmutableMap<String, ImmutableSet<Double>> result = resolve(
      collect(
        table,
        groupingBy(
          stringFromRow("key"),
          mapping(doubleFromRow("value"), toSet())
        )
      ),
      GLOBAL_SCOPE
    ).get();

    assertThat(result).containsExactly(
      Map.entry("A", ImmutableSet.of(1.5, 3.5)),
      Map.entry("B", ImmutableSet.of(2.5))
    );
  }

  @Test
  void aColumnTablesawReadsAsNumbersFailsThroughTablesawsOwnError() {
    final Table table = Table.create(IntColumn.create("code", 12));
    final var reader = resolve(stringFromRow("code"), GLOBAL_SCOPE).get();

    assertThatThrownBy(() -> reader.apply(table.row(0))).isInstanceOf(
      IllegalArgumentException.class
    );
  }
}
