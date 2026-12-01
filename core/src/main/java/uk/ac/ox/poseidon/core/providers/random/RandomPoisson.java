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

package uk.ac.ox.poseidon.core.providers.random;

import lombok.RequiredArgsConstructor;
import sim.util.distribution.Poisson;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A value that is a Poisson-distributed random integer with the given mean on
 * each call, drawn from the simulation's shared RNG. Built via
 * {@link Factories#randomPoisson(double)} in this package.
 */
@RequiredArgsConstructor
public class RandomPoisson implements Reporter<Object, Object, Integer> {

  private final Poisson poisson;

  @Override
  public Integer apply(final Object context, final Object argument) {
    return poisson.nextInt();
  }
}
