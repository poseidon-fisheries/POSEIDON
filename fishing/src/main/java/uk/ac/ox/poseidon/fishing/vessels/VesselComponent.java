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

package uk.ac.ox.poseidon.fishing.vessels;

import java.util.Optional;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * One of a vessel's components, such as its gear: what builds it, a single
 * factory ({@link FactoryComponent}) or the factory a vessel attribute
 * selects ({@link VaryingComponent}). The vessel keeps its current selection
 * under this key, compared by identity. Each selected factory gives the same
 * instance as a direct resolution for that owner. Use {@link #of} or
 * {@link #findIn} to read the current selection. As a reporter this component
 * reads the given vessel's selection.
 *
 * @param <T> the type of the component
 */
public sealed interface VesselComponent<T>
  extends ReporterFactory<Scope, Vessel, Object, T>
  permits FactoryComponent, VaryingComponent
{
  /**
   * @param vessel the vessel whose component to read
   * @return {@code vessel}'s current component
   * @throws IllegalStateException if {@code vessel} has none, or was not
   *                               created with this component
   */
  default T of(final Vessel vessel) {
    return findIn(vessel).orElseThrow(() ->
      new IllegalStateException(
        "Vessel " + vessel.getId() + " has no component " + this
      )
    );
  }

  /**
   * @param vessel the vessel whose component to read
   * @return {@code vessel}'s current component, or nothing if it has none
   * @throws IllegalStateException if {@code vessel} was not created with this
   *                               component
   */
  default Optional<T> findIn(final Vessel vessel) {
    return vessel.findComponent(this);
  }
}
