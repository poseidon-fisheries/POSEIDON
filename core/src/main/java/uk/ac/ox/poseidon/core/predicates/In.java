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

package uk.ac.ox.poseidon.core.predicates;

import static uk.ac.ox.poseidon.core.utils.Preconditions.checkNotMissing;

import java.util.Collection;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A yes/no reporter that is true iff the thing tested is a member of a
 * collection read under the context. Throws an {@link IllegalArgumentException}
 * if the value looked up is missing ({@code NaN} or {@code null}); collection
 * members are not checked, and infinities compare as usual. Built via
 * {@link Factories#in(uk.ac.ox.poseidon.core.ReporterFactory)} in this package.
 *
 * @param <C> the type of the context the reference is read under
 * @param <T> the type of the thing tested
 */
@RequiredArgsConstructor
public class In<C, T> implements Reporter<C, T, Boolean> {

  private final @NonNull Reporter<
    ? super C,
    ? super Void,
    ? extends Collection<? extends T>
  > members;

  @Override
  public Boolean apply(final C context, final T argument) {
    final T checkedArgument = checkNotMissing(
      argument,
      "in can't look up a missing value (%s)." +
        " A rule that can meet missing values must exclude them first.",
      argument
    );
    return members.apply(context, null).contains(checkedArgument);
  }
}
