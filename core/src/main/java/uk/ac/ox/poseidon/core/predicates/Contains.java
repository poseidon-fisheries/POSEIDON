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
 * A yes/no reporter that tests whether the input collection contains the
 * value read under the context. Throws an {@link IllegalArgumentException} if
 * the value looked up is missing ({@code NaN} or {@code null}); collection
 * members are not checked, and infinities compare as usual. Built via
 * {@link Factories Factories.contains(...)} in this package.
 *
 * @param <C> the type of the context
 * @param <E> the type of the collection's elements
 */
@RequiredArgsConstructor
public class Contains<
  C,
  E
> implements Reporter<C, Collection<? extends E>, Boolean> {

  private final @NonNull Reporter<? super C, ? super Void, ? extends E> value;

  @Override
  public Boolean apply(
    final C context,
    final Collection<? extends E> collection
  ) {
    final E soughtValue = value.apply(context, null);
    final E checkedSoughtValue = checkNotMissing(
      soughtValue,
      "contains can't look up a missing value (%s).",
      soughtValue
    );
    return collection.contains(checkedSoughtValue);
  }
}
