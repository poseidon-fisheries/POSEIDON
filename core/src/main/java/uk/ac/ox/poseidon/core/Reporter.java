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

package uk.ac.ox.poseidon.core;

import java.util.function.BiFunction;

/**
 * Computes and reports a result when asked for its context, with an input when
 * its question takes one. The result is computed at that moment and is not
 * kept for later answers. A reporter has nothing of its own: it answers from
 * its inputs and from the context it is asked about, and one reporter answers
 * for every agent. State it needs, such as a counter, is a component of its own
 * that the reporter takes as an input.
 *
 * <p>
 * A reporter that neither reads its context or input nor passes it on
 * declares {@code Object} there, so that it fits wherever any is given. The
 * context has no type bound, so it can also be a void context or captured
 * agent state.
 *
 * @param <C> the type of the context
 * @param <T> the type of the input
 * @param <R> the type of the result
 */
@FunctionalInterface
public interface Reporter<C, T, R> extends BiFunction<C, T, R> {}
