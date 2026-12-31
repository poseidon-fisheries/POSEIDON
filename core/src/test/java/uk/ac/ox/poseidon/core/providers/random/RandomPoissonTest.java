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

import static org.assertj.core.api.Assertions.assertThat;

import ec.util.MersenneTwisterFast;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import sim.util.distribution.Poisson;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * A random Poisson draws from the distribution whose mean its reporter gives
 * on each draw, asked with the context and input of the draw.
 */
class RandomPoissonTest {

  @Test
  void passesTheDrawsInputToTheMeanReporter() {
    final RandomPoisson<Object, Double> poissonSampler = new RandomPoisson<>(
      (_, argument) -> argument,
      new MersenneTwisterFast(42)
    );
    final Poisson referenceSampler = new Poisson(
      20,
      new MersenneTwisterFast(42)
    );

    assertThat(poissonSampler.apply(null, 20.0)).isEqualTo(
      referenceSampler.nextInt()
    );
    assertThat(poissonSampler.apply(null, 50.0)).isEqualTo(
      referenceSampler.nextInt(50.0)
    );
  }

  @Test
  void returnsTheNextDrawAtTheMeanReported() {
    final RandomPoisson<Object, Object> random = new RandomPoisson<>(
      (context, argument) -> 20.0,
      new MersenneTwisterFast(42)
    );
    final Poisson expected = new Poisson(20, new MersenneTwisterFast(42));

    assertThat(random.apply(null, null))
      .isPositive()
      .isEqualTo(expected.nextInt());
  }

  @Test
  void readsTheMeanAgainOnEachDraw() {
    final AtomicReference<Double> mean = new AtomicReference<>(1.0);
    final Reporter<Object, Object, Double> liveMean = (context, argument) ->
      mean.get();
    final RandomPoisson<Object, Object> random = new RandomPoisson<>(
      liveMean,
      new MersenneTwisterFast(7)
    );
    final Poisson expected = new Poisson(1.0, new MersenneTwisterFast(7));

    final int first = random.apply(null, null);
    mean.set(500.0);
    final int second = random.apply(null, null);

    assertThat(first).isEqualTo(expected.nextInt(1.0));
    assertThat(second).isEqualTo(expected.nextInt(500.0));
  }

  @Test
  void asksTheMeanForTheContextOfTheDraw() {
    final RandomPoisson<Double, Object> random = new RandomPoisson<>(
      (context, argument) -> context,
      new MersenneTwisterFast(1)
    );

    assertThat(random.apply(1000.0, null)).isGreaterThan(500);
  }
}
