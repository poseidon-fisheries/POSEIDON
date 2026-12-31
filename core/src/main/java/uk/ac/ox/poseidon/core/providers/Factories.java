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

package uk.ac.ox.poseidon.core.providers;

import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.ReporterFactory;

/**
 * Factories for a reporter that shifts another reporter's integer result by a
 * fixed amount.
 */
public final class Factories {

  private Factories() {}

  /**
   * Asks the delegate with the same context and input.
   *
   * @param delegate factory for the reporter of the integer to shift
   * @param shift    the amount to add to the delegate's result
   * @return a {@link DerivedLevelFactory} for the shifted integer
   * @see ShiftedIntFactory
   */
  public static <C, T> ShiftedIntFactory<C, T> shiftedInt(
    final ReporterFactory<? super C, ? super T, Integer> delegate,
    final int shift
  ) {
    return new ShiftedIntFactory<>(delegate, shift);
  }
}
