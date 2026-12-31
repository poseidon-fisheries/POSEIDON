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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;

class DateTimePartsTest {

  private static final LocalDateTime ARRIVAL_DATE_TIME = LocalDateTime.of(
    2026,
    12,
    31,
    13,
    45
  );
  private static final Reporter<
    Object,
    LocalDateTime,
    LocalDateTime
  > ARRIVAL_DATE_TIME_SOURCE = (_, dateTime) -> dateTime;

  @Test
  void readsTheArrivalDateFromTheInput() {
    assertThat(
      new DateOf<>(ARRIVAL_DATE_TIME_SOURCE).apply(null, ARRIVAL_DATE_TIME)
    ).isEqualTo(LocalDate.of(2026, 12, 31));
  }

  @Test
  void readsTheArrivalWeekdayFromTheInput() {
    assertThat(
      new DayOfWeekOf<>(ARRIVAL_DATE_TIME_SOURCE).apply(null, ARRIVAL_DATE_TIME)
    ).isEqualTo(DayOfWeek.THURSDAY);
  }

  @Test
  void readsTheArrivalTimeOfDayFromTheInput() {
    assertThat(
      new TimeOfDayOf<>(ARRIVAL_DATE_TIME_SOURCE).apply(null, ARRIVAL_DATE_TIME)
    ).isEqualTo(LocalTime.of(13, 45));
  }

  @Test
  void readsTheArrivalYearFromTheInput() {
    assertThat(
      new YearOf<>(ARRIVAL_DATE_TIME_SOURCE).apply(null, ARRIVAL_DATE_TIME)
    ).isEqualTo(2026);
  }
}
