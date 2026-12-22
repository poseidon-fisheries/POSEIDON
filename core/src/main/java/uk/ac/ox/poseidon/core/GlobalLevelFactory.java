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

import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * A {@link Factory} whose produced object is kept in the factory's own {@link Components},
 * regardless of the scope it's resolved against — so one instance is shared
 * across every simulation that reaches this factory object.
 * <p>
 * Use it for a product that is nobody's in the world being modelled, neither an
 * agent's nor a run's, and is built from plain values only: a value, a
 * calculation or a fixed description of the world, with no state of its own.
 * A factory with {@link Factory}-typed inputs is a {@link DerivedLevelFactory}
 * instead, which is global when its inputs are and narrower when one is not.
 */
@NoArgsConstructor
@SuperBuilder(toBuilder = true)
public abstract class GlobalLevelFactory<P> extends ComponentFactory<
  Scope,
  Scope,
  P
> {

  @Override
  protected Class<Scope> scopeClass() {
    return Scope.class;
  }
}
