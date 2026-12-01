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

/**
 * A factory of a reporter without input. The reporter reads the context its
 * caller supplies and ignores its input. A reporter that does not depend on
 * its context, such as a constant or the current date, declares {@code Object}
 * as its context and fits wherever any context is supplied.
 *
 * <p>
 * This specialised factory type preserves the value overloads of combinators:
 * all-value arguments select the value overload, while a mix of values and
 * other reporters selects the reporter overload.
 *
 * @param <S> the scope this factory resolves against
 * @param <C> the type of the context
 * @param <R> the type of the result
 */
public interface ValueFactory<
  S extends Scope,
  C,
  R
> extends ReporterFactory<S, C, Object, R> {}
