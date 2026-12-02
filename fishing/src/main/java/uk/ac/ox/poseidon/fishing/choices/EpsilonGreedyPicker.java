/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import static com.google.common.base.Preconditions.checkNotNull;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkUnitRange;

import ec.util.MersenneTwisterFast;
import java.util.Optional;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Picks for its context: with probability {@code epsilon}, explores (asks the
 * explorer); otherwise exploits (asks the exploiter), falling back to exploring
 * if the exploiter has nothing to offer. It passes its context to epsilon and
 * to the pickers it holds.
 *
 * @param <A> the context it picks for
 * @param <O> the option type
 */
public class EpsilonGreedyPicker<
  A,
  O
> implements Reporter<A, Object, Optional<O>> {

  private final Reporter<? super A, ? super Void, Double> epsilon;
  private final Reporter<
    ? super A,
    ? super Void,
    ? extends Optional<O>
  > explorer;
  private final Reporter<
    ? super A,
    ? super Void,
    ? extends Optional<O>
  > exploiter;
  private final MersenneTwisterFast rng;

  /**
   * @param epsilon   gives the probability of exploring instead of exploiting,
   *                  in {@code [0, 1]}, read for the context on each choice
   * @param explorer  gives an exploratory option for the context
   * @param exploiter gives the currently-best-known option for the context
   * @param rng       the RNG to draw the explore/exploit decision from
   */
  EpsilonGreedyPicker(
    final Reporter<? super A, ? super Void, Double> epsilon,
    final Reporter<? super A, ? super Void, ? extends Optional<O>> explorer,
    final Reporter<? super A, ? super Void, ? extends Optional<O>> exploiter,
    final MersenneTwisterFast rng
  ) {
    this.epsilon = checkNotNull(epsilon);
    this.explorer = checkNotNull(explorer);
    this.exploiter = checkNotNull(exploiter);
    this.rng = checkNotNull(rng);
  }

  /**
   * @param context the context to choose for
   * @return the exploiter's pick with probability {@code 1 - epsilon} (else the
   *         explorer's), falling back to the explorer if the exploiter returns
   *         an empty {@code Optional}
   * @throws IllegalArgumentException if the context's epsilon falls outside
   *                                  {@code [0, 1]}
   */
  @Override
  public Optional<O> apply(final A context, final Object argument) {
    final double epsilon = checkUnitRange(
      this.epsilon.apply(context, null),
      "epsilon"
    );
    final boolean explore = rng.nextBoolean(epsilon);
    final Optional<O> exploited = explore
      ? Optional.empty()
      : exploiter.apply(context, null);
    return exploited.or(() -> explorer.apply(context, null));
  }
}
