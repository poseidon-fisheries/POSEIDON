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
import java.util.function.Supplier;

/**
 * Explores with probability {@code epsilon}. Otherwise it asks the exploiter
 * and falls back to the explorer if the exploiter has no option.
 *
 * @param <O> the option type
 */
public class EpsilonGreedyPicker<O> implements Picker<O> {

  private final Supplier<Double> epsilon;
  private final Picker<O> explorer;
  private final Picker<O> exploiter;
  private final MersenneTwisterFast rng;

  /**
   * @param epsilon   gives the probability of exploring instead of exploiting,
   *                  in {@code [0, 1]}, read on each pick
   * @param explorer  gives an exploratory option
   * @param exploiter gives the currently-best-known option
   * @param rng       the RNG to draw the explore/exploit decision from
   */
  EpsilonGreedyPicker(
    final Supplier<Double> epsilon,
    final Picker<O> explorer,
    final Picker<O> exploiter,
    final MersenneTwisterFast rng
  ) {
    this.epsilon = checkNotNull(epsilon);
    this.explorer = checkNotNull(explorer);
    this.exploiter = checkNotNull(exploiter);
    this.rng = checkNotNull(rng);
  }

  /**
   * @return the exploiter's pick with probability {@code 1 - epsilon} (else the
   *         explorer's), falling back to the explorer if the exploiter returns
   *         an empty {@code Optional}
   * @throws IllegalArgumentException if epsilon falls outside
   *                                  {@code [0, 1]}
   */
  @Override
  public Optional<O> pick() {
    final double epsilon = checkUnitRange(this.epsilon.get(), "epsilon");
    final boolean explore = rng.nextBoolean(epsilon);
    final Optional<O> exploited = explore ? Optional.empty() : exploiter.pick();
    return exploited.or(explorer::pick);
  }
}
