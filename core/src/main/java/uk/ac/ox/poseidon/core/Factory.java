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
 * A declarative description of a component, the type scenarios declare their
 * factory fields and parameters with (see
 * {@code docs/coding-rules/factories-and-scenarios.md}).
 * Every factory is a {@link ComponentFactory}: core resolves it with
 * {@link Scope#resolve}, and refuses a factory of any other class. Interfaces
 * such as {@link ReporterFactory} extend this one to name what a component
 * factory builds. Scenario-building code composes {@code Factory}-returning
 * static helpers; a build obtains its inputs with {@link Scope#resolve}.
 *
 * @param <S> scopes that may resolve this factory
 * @param <P> the type of the product
 */
public interface Factory<S extends Scope, P> extends ComponentSource<S, P> {}
