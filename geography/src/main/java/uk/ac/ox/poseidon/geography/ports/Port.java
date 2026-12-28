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

package uk.ac.ox.poseidon.geography.ports;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import lombok.Value;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.Located;

/**
 * A named point on the coast, identified by its code within the model's
 * {@link Ports}.
 * From the land cells in the harbour's own cell and its eight neighbours,
 * placement takes the point nearest the harbour where land touches water.
 * This includes corners and water excluded from the biology. Ties go to the
 * westernmost point, then the northernmost. A harbour with no coast in its
 * neighbourhood is refused.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class Port implements Located, Destination {

  @NonNull
  String code;

  @NonNull
  String name;

  @NonNull
  Double2D point;
}
