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

package uk.ac.ox.poseidon.fishing.choices;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Optional;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Tries pickers in order and returns the first option given. Later pickers are
 * not invoked once an option is found. An empty list gives no option. It passes
 * its context to the pickers it holds.
 *
 * @param <A> the context it picks for
 * @param <O> the option type
 */
public class FallbackPicker<A, O> implements Reporter<A, Object, Optional<O>> {

  private final ImmutableList<
    Reporter<? super A, ? super Void, ? extends Optional<O>>
  > pickers;

  /** @param pickers the pickers to try in order */
  FallbackPicker(
    final List<
      ? extends Reporter<? super A, ? super Void, ? extends Optional<O>>
    > pickers
  ) {
    this.pickers = ImmutableList.copyOf(pickers);
  }

  @Override
  public Optional<O> apply(final A context, final Object argument) {
    return pickers
      .stream()
      .map(picker -> picker.apply(context, null))
      .flatMap(Optional::stream)
      .findFirst();
  }
}
