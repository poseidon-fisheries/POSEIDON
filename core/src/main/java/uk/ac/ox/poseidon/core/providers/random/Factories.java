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

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import uk.ac.ox.poseidon.core.RandomNumberGeneratorFactory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for reporters that draw a fresh random value, from the simulation's
 * shared RNG, on every call, whatever the context they are asked under.
 */
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for the
   *         simulation's random number generator
   * @see RandomNumberGeneratorFactory
   */
  public static RandomNumberGeneratorFactory rng() {
    return new RandomNumberGeneratorFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link RandomBoolean} with an even (0.5) probability of returning
   *         {@code true}
   * @see RandomBoolean
   */
  public static RandomBooleanFactory randomBoolean() {
    return new RandomBooleanFactory(0.5, rng());
  }

  /**
   * @param probability the probability, in {@code [0, 1]}, that the resulting
   *                    provider returns {@code true}
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link RandomBoolean} with the given probability
   * @see RandomBoolean
   */
  public static RandomBooleanFactory randomBoolean(final double probability) {
    return new RandomBooleanFactory(probability, rng());
  }

  /**
   * @param minimum inclusive lower bound of the returned values
   * @param maximum exclusive upper bound of the returned values
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link RandomDouble} uniformly distributed over the range
   * @see RandomDouble
   */
  public static RandomDoubleFactory randomDouble(
    final double minimum,
    final double maximum
  ) {
    return new RandomDoubleFactory(minimum, maximum, rng());
  }

  /**
   * @param minimum inclusive lower bound of the returned values
   * @param maximum inclusive upper bound of the returned values
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link RandomInt} uniformly distributed over the range
   * @see RandomInt
   */
  public static RandomIntFactory randomInt(
    final int minimum,
    final int maximum
  ) {
    return new RandomIntFactory(minimum, maximum, rng());
  }

  /**
   * @param mean the live mean of each draw
   * @param <S>  the scope type
   * @param <C>  the context the mean is read for
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link RandomPoisson} drawing from the simulation's random number
   *         generator at the mean reported on each draw
   * @see RandomPoisson
   */
  public static <S extends SimulationScope<?>, C> RandomPoissonFactory<
    S,
    C
  > randomPoisson(
    final ReporterFactory<? super S, ? super C, ? super Void, Double> mean
  ) {
    return new RandomPoissonFactory<>(mean, rng());
  }

  /**
   * @param mean the mean of the Poisson distribution the resulting provider
   *             draws from
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link RandomPoisson} with the given mean
   * @see RandomPoisson
   */
  public static RandomPoissonFactory<SimulationScope<?>, Object> randomPoisson(
    final double mean
  ) {
    return randomPoisson(constant(mean));
  }
}
