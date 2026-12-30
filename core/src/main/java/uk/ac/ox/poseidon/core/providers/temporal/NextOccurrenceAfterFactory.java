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

package uk.ac.ox.poseidon.core.providers.temporal;

import static lombok.AccessLevel.PACKAGE;

import com.google.common.collect.ImmutableList;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link DerivedLevelFactory} counterpart of
 * {@link NextOccurrenceAfter}, built via
 * {@link Factories#nextOccurrenceAfter(ReporterFactory, Factory...)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class NextOccurrenceAfterFactory<C> extends ReporterFactory<
  C,
  Object,
  LocalDateTime
> {

  private final ReporterFactory<
    ? super C,
    ? super Void,
    LocalDateTime
  > referenceDateTime;

  @Singular
  private final ImmutableList<
    Factory<? super SimulationScope<?>, ? extends LocalTime>
  > times;

  @Override
  protected Reporter<C, Object, LocalDateTime> newInstance(final Scope scope) {
    return new NextOccurrenceAfter<>(
      resolve(referenceDateTime, scope).get(),
      times
        .stream()
        .map(time -> resolve(time, scope).get())
        .toArray(LocalTime[]::new)
    );
  }
}
