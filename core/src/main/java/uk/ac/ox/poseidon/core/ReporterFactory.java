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
 * A {@link ComponentSource} of a {@link Reporter}, which computes and reports a result
 * when asked for its context, with an input when its question takes one.
 * A reporter that ignores its context or input declares {@code Object} there,
 * so it fits wherever any context or input is given.
 *
 * @param <S> the scope this factory resolves against
 * @param <X> the type of the context
 * @param <T> the type of the input
 * @param <R> the type of the result
 */
public interface ReporterFactory<
  S extends Scope,
  X,
  T,
  R
> extends Factory<S, Reporter<X, T, R>> {}
