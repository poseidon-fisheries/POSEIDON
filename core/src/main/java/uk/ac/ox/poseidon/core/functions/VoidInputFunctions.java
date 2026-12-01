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

package uk.ac.ox.poseidon.core.functions;

import java.util.function.Function;
import java.util.function.Supplier;

/** Functions that supply no input to a contextualised reporter. */
public final class VoidInputFunctions {

  private VoidInputFunctions() {}

  /**
   * @param function a function accepting {@code Void} as its input
   * @return a supplier passing {@code null} on each call to the function
   */
  public static <R> Supplier<R> toSupplier(
    final Function<? super Void, ? extends R> function
  ) {
    return () -> function.apply(null);
  }
}
