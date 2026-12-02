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

package uk.ac.ox.poseidon.core.time.windows;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for a {@link DailyTimeWindow}. Built via
 * {@link Factories#dailyTimeWindow(ReporterFactory, ReporterFactory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class DailyTimeWindowFactory<
  S extends Scope,
  C
> extends DerivedLevelFactory<S, TimeWindow<C>> {

  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    LocalTime
  > startTime;
  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    LocalTime
  > endTime;

  @Override
  protected TimeWindow<C> newInstance(final S scope) {
    return new DailyTimeWindow<>(
      resolve(startTime, scope).get(),
      resolve(endTime, scope).get()
    );
  }
}
