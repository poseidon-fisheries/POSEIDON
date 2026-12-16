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

package uk.ac.ox.poseidon.core.predicates.logical;

import java.util.Collection;
import lombok.NonNull;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A yes/no reporter that is true iff every one of its component reporters is
 * true of the thing tested, under the same context (vacuously true for zero
 * components). Built via {@link Factories Factories.allOf(...)} in this
 * package.
 * The reporters are tested in order, stopping at the first false result.
 *
 * @param <C> the type of the context
 * @param <T> the type of the thing tested
 */
public class AllOf<C, T> implements Reporter<C, T, Boolean> {

  // Using an array for performance reasons
  @NonNull
  private final Reporter<? super C, ? super T, Boolean>[] predicates;

  /** @param predicates the component reporters */
  @SuppressWarnings("unchecked")
  public AllOf(
    final Collection<
      ? extends Reporter<? super C, ? super T, Boolean>
    > predicates
  ) {
    this.predicates = predicates.toArray(Reporter[]::new);
  }

  // A loop, not a stream: this runs for every option the legality check
  // tests, and the stream's overhead showed in profiles.
  @Override
  @SuppressWarnings("checkstyle:ReturnCount")
  public Boolean apply(final C context, final T argument) {
    for (final Reporter<? super C, ? super T, Boolean> predicate : predicates) {
      if (!predicate.apply(context, argument)) {
        return false;
      }
    }
    return true;
  }
}
