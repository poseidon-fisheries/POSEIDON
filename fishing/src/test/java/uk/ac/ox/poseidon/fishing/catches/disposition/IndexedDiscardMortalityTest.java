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

package uk.ac.ox.poseidon.fishing.catches.disposition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

class IndexedDiscardMortalityTest {

  @Test
  void appliesMortalityRatesToDiscardedAlive() {
    final Species a = new Species("A", null, null);
    final Species b = new Species("B", null, null);
    final SpeciesIndex index = SpeciesIndex.of(a, b);
    final Bucket discardedAlive = Bucket.of(new double[] { 10.0, 20.0 }, index);
    final SpeciesIndexedDoubleArray rates = SpeciesIndexedDoubleArray.of(
      new double[] { 0.1, 0.0 },
      index
    );
    final IndexedDiscardMortality process = new IndexedDiscardMortality(rates);
    final Bucket deaths = process.deaths(discardedAlive, null);

    assertThat(deaths.getKg(a)).isEqualTo(1.0);
    assertThat(deaths.getKg(b)).isZero();
  }

  @Test
  void rejectsARateOutsideTheUnitRange() {
    final SpeciesIndex index = SpeciesIndex.of(new Species("A", null, null));

    assertThatThrownBy(() ->
      new IndexedDiscardMortality(
        SpeciesIndexedDoubleArray.of(new double[] { -0.5 }, index)
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("mortality rate");
  }

  @Test
  void refusesDiscardsWithASpeciesThatHasNoRate() {
    final Species a = new Species("A", null, null);
    final Species b = new Species("B", null, null);
    final SpeciesIndexedDoubleArray rates = SpeciesIndexedDoubleArray.of(
      new double[] { 0.5 },
      SpeciesIndex.of(a)
    );
    final IndexedDiscardMortality process = new IndexedDiscardMortality(rates);
    final Bucket discards = Bucket.of(a, 10.0).add(Bucket.of(b, 5.0));

    assertThatThrownBy(() -> process.deaths(discards, null))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(b.toString());
  }
}
