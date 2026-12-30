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

import static lombok.AccessLevel.PACKAGE;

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
 * A {@link GlobalLevelFactory} for a {@link MonthDay}, built via
 * {@link Factories Factories.monthDay(...)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MonthDayFactory extends GlobalLevelFactory<MonthDay> {

  private final int month;
  private final int dayOfMonth;

  /**
   * @param month      the month
   * @param dayOfMonth the day of the month
   */
  MonthDayFactory(final Month month, final int dayOfMonth) {
    this(month.getValue(), dayOfMonth);
  }

  @Override
  protected MonthDay newInstance(final Scope scope) {
    return MonthDay.of(month, dayOfMonth);
  }
}
