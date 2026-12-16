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

import static com.google.common.base.Preconditions.checkArgument;
import static java.time.temporal.ChronoUnit.DAYS;

import java.time.temporal.ChronoUnit;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for a {@link DurationFromRow}. Built via
 * {@link Factories#durationFromRow} and {@link Factories#hoursFromRow}.
 *
 * @param <S> the scope
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class DurationFromRowFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  DurationFromRow
> {

  private final String columnName;
  private final ChronoUnit timeUnit;

  /**
   * The builder, begun by hand to check the time unit when it is set:
   * {@code @SuperBuilder} fills in the rest. Its check for a hand-written
   * builder constructor does not see one on a generic class.
   */
  public abstract static class DurationFromRowFactoryBuilder<
    S extends Scope,
    C extends DurationFromRowFactory<S>,
    B extends DurationFromRowFactoryBuilder<S, C, B>
  > extends DerivedLevelFactory.DerivedLevelFactoryBuilder<
    S,
    DurationFromRow,
    C,
    B
  > {

    /**
     * @throws IllegalArgumentException if the unit's duration is estimated and
     *                                  the unit is not {@code DAYS}
     */
    public B timeUnit(final ChronoUnit timeUnit) {
      checkArgument(
        timeUnit == null || timeUnit == DAYS || !timeUnit.isDurationEstimated(),
        "Time unit %s has an estimated duration",
        timeUnit == null ? null : timeUnit.name()
      );
      this.timeUnit = timeUnit;
      return self();
    }
  }

  @Override
  protected DurationFromRow newInstance(final S scope) {
    return new DurationFromRow(columnName, timeUnit);
  }
}
