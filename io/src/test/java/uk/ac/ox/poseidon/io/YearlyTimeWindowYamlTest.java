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

package uk.ac.ox.poseidon.io;

import static java.time.Month.APRIL;
import static java.time.Month.MARCH;
import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.monthDay;
import static uk.ac.ox.poseidon.core.time.windows.Factories.yearlyTimeWindow;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.time.DateTimeFactory;
import uk.ac.ox.poseidon.core.time.windows.TimeWindow;
import uk.ac.ox.poseidon.core.time.windows.YearlyTimeWindowFactory;

/** A yearly time window is written and loaded with its month-day ends. */
class YearlyTimeWindowYamlTest {

  private static final Scenario SCENARIO = Scenario.builder()
    .startingDateTime(new DateTimeFactory(2000, 1, 1, 0, 0, 0))
    .component(
      "season",
      yearlyTimeWindow(monthDay(MARCH, 1), monthDay(APRIL, 30))
    )
    .build();

  @SuppressWarnings("unchecked")
  private static TimeWindow<Object> seasonOf(final Scenario scenario) {
    return resolve(
      (YearlyTimeWindowFactory<Scope, Object>) scenario.component(
        "season",
        YearlyTimeWindowFactory.class
      ),
      GLOBAL_SCOPE
    ).get();
  }

  @Test
  void survivesARoundTripThroughYaml() {
    final var writer = new ScenarioWriter();
    final var yaml = writer.write(SCENARIO);

    final var loaded = new ScenarioLoader().load(yaml);

    assertThat(writer.write(loaded)).isEqualTo(yaml);
    final var season = seasonOf(loaded);
    assertThat(
      season.isOpenAt(null, LocalDateTime.of(2000, 3, 1, 0, 0))
    ).isTrue();
    assertThat(
      season.isOpenAt(null, LocalDateTime.of(2000, 4, 30, 12, 0))
    ).isTrue();
    assertThat(
      season.isOpenAt(null, LocalDateTime.of(2000, 5, 1, 0, 0))
    ).isFalse();
  }
}
