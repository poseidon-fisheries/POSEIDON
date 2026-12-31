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

package uk.ac.ox.poseidon.core.providers.random;

import static lombok.AccessLevel.PACKAGE;

import ec.util.MersenneTwisterFast;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link RandomPoisson}, built
 * via {@link Factories#randomPoisson}.
 *
 * @param <C> the context type of the draw
 * @param <T> the type of the input
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RandomPoissonFactory<C, T> extends ReporterFactory<C, T, Integer> {

  private final ReporterFactory<? super C, ? super T, Double> mean;
  private final Factory<
    ? super SimulationScope,
    ? extends MersenneTwisterFast
  > rng;

  @Override
  protected Reporter<C, T, Integer> newInstance(final Scope scope) {
    return new RandomPoisson<>(
      resolve(mean, scope).get(),
      resolve(rng, scope).get()
    );
  }
}
