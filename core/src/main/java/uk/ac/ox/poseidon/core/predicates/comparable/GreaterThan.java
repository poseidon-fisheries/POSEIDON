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
 * A yes/no reporter that is true iff the thing tested is strictly greater than
 * a threshold read under the context. Throws an
 * {@link IllegalArgumentException} if either side is missing ({@code NaN} or
 * {@code null}); infinities compare as usual. Built via {@link Factories
 * Factories.greaterThan(...)} in this package.
 *
 * @param <C> the type of the context the reference is read under
 * @param <T> the {@link Comparable} type of the threshold
 */
@RequiredArgsConstructor
public class GreaterThan<C, T> implements Reporter<C, Comparable<T>, Boolean> {

  private final @NonNull Reporter<
    ? super C,
    ? super Void,
    ? extends T
  > threshold;

  @Override
  public Boolean apply(final C context, final Comparable<T> argument) {
    final T thresholdValue = threshold.apply(context, null);
    final Comparable<T> checkedArgument = checkNotMissing(
      argument,
      "greaterThan can't test a missing value (%s) against %s." +
        " A rule that can meet missing values must exclude them first.",
      argument,
      thresholdValue
    );
    final T checkedThresholdValue = checkNotMissing(
      thresholdValue,
      "greaterThan can't test %s against a missing threshold (%s).",
      argument,
      thresholdValue
    );
    return checkedArgument.compareTo(checkedThresholdValue) > 0;
  }
}
