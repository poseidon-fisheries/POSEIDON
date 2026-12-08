/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.core.time;

import java.time.Month;
import java.time.MonthDay;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link GlobalLevelFactory} for a fixed {@link MonthDay} (a
 * month/day-of-month pair with no year, e.g. for recurring yearly dates). No
 * separate plain component class here: the produced value is a bare JDK type,
 * with no wrapper to carry documentation. Built via
 * {@link Factories#monthDay(int, int)} or
 * {@link Factories#monthDay(java.time.Month, int)}, via {@link #parse}, or as a
 * YAML bean.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MonthDayFactory extends GlobalLevelFactory<MonthDay> {

  private final int month;
  private final int dayOfMonth;

  /**
   * @param month      the month
   * @param dayOfMonth the day of the month
   */
  public MonthDayFactory(final Month month, final int dayOfMonth) {
    this(month.getValue(), dayOfMonth);
  }

  /**
   * @param text a month-day string as accepted by {@link MonthDay#parse} (e.g.
   *             {@code "--12-03"})
   * @return a factory for the parsed month-day
   */
  public static MonthDayFactory parse(final CharSequence text) {
    final var monthDay = MonthDay.parse(text);
    return new MonthDayFactory(
      monthDay.getMonthValue(),
      monthDay.getDayOfMonth()
    );
  }

  @Override
  protected MonthDay newInstance(final Scope scope) {
    return MonthDay.of(month, dayOfMonth);
  }
}
