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

import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;

import ec.util.MersenneTwisterFast;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * A random boolean draws afresh from its RNG on every call, so an even
 * probability yields both values over enough draws.
 */
class RandomBooleanTest {

  @Test
  void drawsBothValuesOverEnoughCallsAtAnEvenProbability() {
    final RandomBoolean random = new RandomBoolean(
      0.5,
      new MersenneTwisterFast(42)
    );

    final Set<Boolean> drawn = IntStream.range(0, 100)
      .mapToObj(i -> random.apply(null, null))
      .collect(toSet());

    assertThat(drawn).containsExactlyInAnyOrder(false, true);
  }
}
