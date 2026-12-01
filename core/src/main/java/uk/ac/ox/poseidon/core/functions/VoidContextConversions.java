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
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Converts a reporter whose context is {@link Void} to a plain {@link Function}
 * for a component with no context to supply. The component's factory converts
 * it once, when it builds. Each call passes {@code null} as the context.
 */
public final class VoidContextConversions {

  private VoidContextConversions() {}

  /**
   * @param reporter a reporter whose context is {@code Void}
   * @return a function supplying no context to the reporter
   */
  public static <T, R> Function<T, R> toFunction(
    final Reporter<? super Void, ? super T, ? extends R> reporter
  ) {
    return argument -> reporter.apply(null, argument);
  }
}
