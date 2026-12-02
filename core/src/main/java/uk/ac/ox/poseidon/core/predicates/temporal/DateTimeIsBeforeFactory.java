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

package uk.ac.ox.poseidon.core.predicates.temporal;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link DateTimeIsBefore}, built
 * via {@link Factories#dateTimeIsBefore(uk.ac.ox.poseidon.core.ReporterFactory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class DateTimeIsBeforeFactory<S extends Scope, C>
  extends DerivedLevelFactory<S, Reporter<C, LocalDateTime, Boolean>>
  implements ReporterFactory<S, C, LocalDateTime, Boolean>
{

  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    ? extends LocalDateTime
  > referenceDateTime;

  @Override
  protected Reporter<C, LocalDateTime, Boolean> newInstance(final S scope) {
    return new DateTimeIsBefore<>(resolve(referenceDateTime, scope).get());
  }
}
