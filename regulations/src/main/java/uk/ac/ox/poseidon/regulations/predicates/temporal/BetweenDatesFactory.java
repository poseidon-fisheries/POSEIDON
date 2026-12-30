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

package uk.ac.ox.poseidon.regulations.predicates.temporal;

import static lombok.AccessLevel.PACKAGE;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.regulations.TemporalAction;

/**
 * A {@link DerivedLevelFactory} for a {@link BetweenDates}. Built via
 * {@link Factories#betweenDates}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class BetweenDatesFactory
  extends ReporterFactory<Object, TemporalAction<?>, Boolean>
{

  private final Factory<
    ? super SimulationScope<?>,
    ? extends LocalDate
  > startDate;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends LocalDate
  > endDate;

  @Override
  protected Reporter<Object, TemporalAction<?>, Boolean> newInstance(
    final Scope scope
  ) {
    return new BetweenDates(
      resolve(startDate, scope).get(),
      resolve(endDate, scope).get()
    );
  }
}
