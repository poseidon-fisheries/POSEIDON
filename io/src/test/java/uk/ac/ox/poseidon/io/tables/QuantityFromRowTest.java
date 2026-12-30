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
import static si.uom.NonSI.KNOT;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.io.tables.Factories.massFromRow;
import static uk.ac.ox.poseidon.io.tables.Factories.speedFromRow;

import java.time.LocalDate;
import javax.measure.quantity.Mass;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.IntColumn;
import tech.tablesaw.api.Table;
import tech.units.indriya.quantity.Quantities;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

final class QuantityFromRowTest {

  @Test
  void readsSpeedInKnots() {
    final Table table = Table.create(
      DoubleColumn.create("cruising_speed_in_knots", 8.5)
    );
    final var reader = resolve(
      speedFromRow("cruising_speed_in_knots", KNOT),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(
      Quantities.getQuantity(8.5, KNOT)
    );
  }

  @Test
  void readsMassFromAnIntegerColumn() {
    final Table table = Table.create(
      IntColumn.create("hold_capacity_in_kg", 10, 20)
    );
    final var reader = resolve(
      massFromRow("hold_capacity_in_kg", KILOGRAM),
      GLOBAL_SCOPE
    ).get();

    assertThat(reader.apply(table.row(0))).isEqualTo(
      Quantities.getQuantity(10, KILOGRAM)
    );
  }

  @Test
  void rejectsAUnitOfTheWrongDimensionWhenBuildingTheReader() {
    final var factory = factory("capacity", "kn", Mass.class.getName());

    assertThatThrownBy(() -> resolve(factory, GLOBAL_SCOPE).get())
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("kn");
  }

  @Test
  void rejectsAnUnparseableUnitWhenBuildingTheFactory() {
    assertThatThrownBy(() ->
      factory("capacity", "bad-unit", Mass.class.getName())
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("bad-unit");
  }

  @Test
  void rejectsANonQuantityClassWhenBuildingTheFactory() {
    assertThatThrownBy(() -> factory("capacity", "kg", String.class.getName()))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(String.class.getName());
  }

  @Test
  void rejectsAUnitOfTheWrongDimensionWhenBuildingTheReaderFromYaml() {
    final var factory = loadedFactory(yamlWithUnit("kn"));

    assertThatThrownBy(() -> resolve(factory, GLOBAL_SCOPE).get())
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("kn");
  }

  @Test
  void rejectsAnUnparseableUnitWhenLoadingYaml() {
    final String yaml = yamlWithUnit("bad-unit");

    assertThatThrownBy(() ->
      new ScenarioLoader().load(yaml)
    ).hasStackTraceContaining("bad-unit");
  }

  private static QuantityFromRowFactory<Scope, Mass> factory(
    final String columnName,
    final String unitString,
    final String quantityClassName
  ) {
    return QuantityFromRowFactory.<Scope, Mass>builder()
      .columnName(columnName)
      .unitString(unitString)
      .quantityClassName(quantityClassName)
      .build();
  }

  @SuppressWarnings("unchecked")
  private static QuantityFromRowFactory<Scope, Mass> loadedFactory(
    final String yaml
  ) {
    return new ScenarioLoader()
      .load(yaml)
      .component("reader", QuantityFromRowFactory.class);
  }

  private static String yamlWithUnit(final String unitString) {
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", massFromRow("capacity", KILOGRAM))
      .build();
    return new ScenarioWriter()
      .write(scenario)
      .replace("unitString: kg", "unitString: " + unitString);
  }

  @Test
  void retainsTheQuantityClassAndUnitThroughYaml() {
    final var factory = speedFromRow("cruising_speed_in_knots", KNOT);
    final var scenario = Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .component("reader", factory)
      .build();
    final var yaml = new ScenarioWriter().write(scenario);

    final var loaded = new ScenarioLoader().load(yaml);

    assertThat(
      loaded.component("reader", QuantityFromRowFactory.class)
    ).isEqualTo(factory);
  }
}
