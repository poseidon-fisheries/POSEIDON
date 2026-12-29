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

package uk.ac.ox.poseidon.core.predicates.comparable;

import static uk.ac.ox.poseidon.core.utils.Preconditions.checkNotMissing;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A yes/no reporter that is true iff the thing tested lies between a minimum
 * and a maximum, both read under the context, and each independently inclusive
 * or exclusive. Throws an {@link IllegalArgumentException} if the value tested
 * or either bound is missing ({@code NaN} or {@code null}); both bounds are
 * always checked, and infinities compare as usual. Built via {@link Factories
 * Factories.between(...)} in this package.
 *
 * @param <C> the type of the context the reference is read under
 * @param <T> the {@link Comparable} type of the bounds
 */
@RequiredArgsConstructor
public class Between<C, T> implements Reporter<C, Comparable<T>, Boolean> {

  private final @NonNull Reporter<? super C, ? super Void, ? extends T> minimum;
  private final @NonNull Reporter<? super C, ? super Void, ? extends T> maximum;
  private final boolean includeMinimum;
  private final boolean includeMaximum;

  @Override
  public Boolean apply(final C context, final Comparable<T> argument) {
    final T lowerBound = minimum.apply(context, null);
    final T upperBound = maximum.apply(context, null);
    final Comparable<T> checkedArgument = checkNotMissing(
      argument,
      "between can't test a missing value (%s) against %s and %s." +
        " A rule that can meet missing values must exclude them first.",
      argument,
      lowerBound,
      upperBound
    );
    final T checkedLowerBound = checkNotMissing(
      lowerBound,
      "between can't test %s against a missing minimum (%s).",
      argument,
      lowerBound
    );
    final T checkedUpperBound = checkNotMissing(
      upperBound,
      "between can't test %s against a missing maximum (%s).",
      argument,
      upperBound
    );
    final int comparisonToMinimum = checkedArgument.compareTo(
      checkedLowerBound
    );
    final int comparisonToMaximum = checkedArgument.compareTo(
      checkedUpperBound
    );
    return (
      (includeMinimum ? comparisonToMinimum >= 0 : comparisonToMinimum > 0) &&
      (includeMaximum ? comparisonToMaximum <= 0 : comparisonToMaximum < 0)
    );
  }
}
