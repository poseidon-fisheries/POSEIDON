/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import java.time.Period;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link GlobalLevelFactory} for a fixed {@link Period}. No separate plain
 * component class here: the produced value is a bare JDK type, with no wrapper
 * to carry documentation. Built via {@link Factories Factories.period(...)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class PeriodFactory extends GlobalLevelFactory<Period> {

  private final int years;
  private final int months;
  private final int days;

  /**
   * @param period the period to decompose into years/months/days
   */
  PeriodFactory(final Period period) {
    this.years = period.getYears();
    this.months = period.getMonths();
    this.days = period.getDays();
  }

  /**
   * @param iso8601Period an ISO-8601 period string (e.g. {@code "P1Y2M"}), as
   *                      accepted by {@link Period#parse}
   */
  PeriodFactory(final String iso8601Period) {
    this(Period.parse(iso8601Period));
  }

  @Override
  protected Period newInstance(final Scope scope) {
    return Period.of(years, months, days);
  }
}
