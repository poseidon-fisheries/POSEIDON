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
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * Picks for a vessel: with probability {@code epsilon}, explores (asks the
 * explorer); otherwise exploits (asks the exploiter), falling back to exploring
 * if the exploiter has nothing to offer.
 */
public class EpsilonGreedyPicker<O> implements
  Reporter<Vessel, Object, Optional<O>> {

  private final Reporter<? super Vessel, ? super Void, Double> epsilon;
  private final Reporter<
    ? super Vessel,
    ? super Void,
    ? extends Optional<O>
  > explorer;
  private final Reporter<
    ? super Vessel,
    ? super Void,
    ? extends Optional<O>
  > exploiter;
  private final MersenneTwisterFast rng;

  /**
   * @param epsilon   gives the probability of exploring instead of exploiting,
   *                  in {@code [0, 1]}, read for the vessel on each choice
   * @param explorer  gives an exploratory option for a vessel
   * @param exploiter gives the currently-best-known option for a vessel
   * @param rng       the RNG to draw the explore/exploit decision from
   */
  EpsilonGreedyPicker(
    final Reporter<? super Vessel, ? super Void, Double> epsilon,
    final Reporter<
      ? super Vessel,
      ? super Void,
      ? extends Optional<O>
    > explorer,
    final Reporter<
      ? super Vessel,
      ? super Void,
      ? extends Optional<O>
    > exploiter,
    final MersenneTwisterFast rng
  ) {
    this.epsilon = checkNotNull(epsilon);
    this.explorer = checkNotNull(explorer);
    this.exploiter = checkNotNull(exploiter);
    this.rng = checkNotNull(rng);
  }

  /**
   * @param vessel the vessel to choose for
   * @return the exploiter's pick with probability {@code 1 - epsilon} (else the
   *         explorer's), falling back to the explorer if the exploiter returns
   *         an empty {@code Optional}
   * @throws IllegalArgumentException if the vessel's epsilon falls outside
   *                                  {@code [0, 1]}
   */
  @Override
  public Optional<O> apply(final Vessel vessel, final Object argument) {
    final double epsilon = checkUnitRange(
      this.epsilon.apply(vessel, null),
      "epsilon"
    );
    final boolean explore = rng.nextBoolean(epsilon);
    final Optional<O> exploited = explore
      ? Optional.empty()
      : exploiter.apply(vessel, null);
    return exploited.or(() -> explorer.apply(vessel, null));
  }
}
