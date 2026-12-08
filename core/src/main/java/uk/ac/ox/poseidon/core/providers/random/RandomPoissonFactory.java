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

import static uk.ac.ox.poseidon.core.Scope.resolve;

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

/**
 * A {@link DerivedLevelFactory} counterpart of {@link RandomPoisson}, built
 * via {@link Factories#randomPoisson}. Its mean is read on each draw.
 *
 * @param <S> the scope type
 * @param <C> the context type of the draw
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RandomPoissonFactory<S extends Scope, C>
  extends DerivedLevelFactory<S, Reporter<C, Object, Integer>>
  implements ReporterFactory<S, C, Object, Integer>
{

  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super Void,
    Double
  > mean;
  private final Factory<? super S, ? extends MersenneTwisterFast> rng;

  @Override
  protected Reporter<C, Object, Integer> newInstance(final S scope) {
    return new RandomPoisson<>(
      resolve(mean, scope).get(),
      resolve(rng, scope).get()
    );
  }
}
