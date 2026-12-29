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

package uk.ac.ox.poseidon.biology.buckets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

final class BiomassBucketIndexedTest {

  private final Species a = new Species("A", null, "A");
  private final Species b = new Species("B", null, "B");
  private final Species c = new Species("C", null, "C");
  private final SpeciesIndex speciesIndex = SpeciesIndex.of(a, b, c);

  @Test
  void takePortionWithSharedIndexScalesPresentSpeciesAndDropsZeroResults() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 0, 30 },
      speciesIndex
    );
    final SpeciesIndexedDoubleArray proportions = SpeciesIndexedDoubleArray.of(
      new double[] { 0.5, 0.9, 0.0 },
      speciesIndex
    );

    final Bucket portion = bucket.takePortion(proportions);

    assertThat(portion.getSpecies()).containsExactly(a);
    assertThat(portion.getKg(a)).isEqualTo(5);
    assertThat(portion.getKg(b)).isZero();
    assertThat(portion.getKg(c)).isZero();
    assertThat(((BiomassBucket) portion).getSpeciesIndex()).isSameAs(
      speciesIndex
    );
  }

  @Test
  void takePortionWithDifferentIndexOmitsMissingSpeciesAndKeepsBucketIndex() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 30 },
      speciesIndex
    );
    final SpeciesIndexedDoubleArray proportions = SpeciesIndexedDoubleArray.of(
      new double[] { 0.5, 0.1 },
      SpeciesIndex.of(b, c)
    );

    final Bucket portion = bucket.takePortion(proportions);

    assertThat(portion.getSpecies()).containsExactly(b, c);
    assertThat(portion.getKg(a)).isZero();
    assertThat(portion.getKg(b)).isEqualTo(10);
    assertThat(portion.getKg(c)).isEqualTo(3);
    assertThat(((BiomassBucket) portion).getSpeciesIndex()).isSameAs(
      speciesIndex
    );
  }

  @Test
  void iterationWithSharedIndexVisitsOnlyPresentSpecies() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 0, 30 },
      speciesIndex
    );
    final Map<Integer, Double> visited = new HashMap<>();
    final Map<Species, Double> missing = new HashMap<>();

    bucket.forEachWithIndex(
      speciesIndex,
      (value, index) -> visited.put(index, value),
      missing::put
    );

    assertThat(visited).containsOnly(Map.entry(0, 10.0), Map.entry(2, 30.0));
    assertThat(missing).isEmpty();
  }

  @Test
  void iterationWithDifferentIndexReportsMissingSpeciesAndUsesOtherPositions() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 30 },
      speciesIndex
    );
    final SpeciesIndex otherIndex = SpeciesIndex.of(b, c);
    final Map<Integer, Double> visited = new HashMap<>();
    final Map<Species, Double> missing = new HashMap<>();

    bucket.forEachWithIndex(
      otherIndex,
      (value, index) -> visited.put(index, value),
      missing::put
    );

    assertThat(visited).containsOnly(Map.entry(0, 20.0), Map.entry(1, 30.0));
    assertThat(missing).containsOnly(Map.entry(a, 10.0));
  }

  @Test
  void creationRejectsArraysShorterOrLongerThanTheSpeciesIndex() {
    assertThatIllegalArgumentException().isThrownBy(() ->
      BiomassBucket.create(new double[] { 10, 20 }, speciesIndex)
    );
    assertThatIllegalArgumentException().isThrownBy(() ->
      BiomassBucket.create(new double[] { 10, 20, 30, 40 }, speciesIndex)
    );
  }

  @Test
  void subtractionOnASharedIndexKeepsRemaindersAndDropsExhaustedSpecies() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 0 },
      speciesIndex
    );
    final Bucket removed = BiomassBucket.create(
      new double[] { 3, 20, 0 },
      speciesIndex
    );

    final Bucket remainder = bucket.subtract(removed);

    assertThat(remainder.getKg(a)).isEqualTo(7);
    assertThat(remainder.getSpecies()).containsExactly(a);
    assertThat(bucket.getKg(a)).isEqualTo(10);
    assertThat(bucket.getKg(b)).isEqualTo(20);
  }

  @Test
  void subtractingAllBiomassOnASharedIndexReturnsTheEmptyBucket() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 0 },
      speciesIndex
    );

    assertThat(bucket.subtract(bucket)).isSameAs(Bucket.empty());
  }

  @Test
  void subtractionRejectsSpeciesOutsideTheIndex() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 0 },
      speciesIndex
    );
    final Species unindexedSpecies = new Species("D", null, "D");
    final Bucket bucketToSubtract = Bucket.of(unindexedSpecies, 1);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.subtract(bucketToSubtract))
      .withMessageContaining(unindexedSpecies.toString())
      .withMessageContaining("1.0");
  }

  @Test
  void subtractionRejectsSpeciesInIndexWithZeroBiomassOnSharedIndex() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 0 },
      speciesIndex
    );
    final Bucket bucketToSubtract = BiomassBucket.create(
      new double[] { 0, 0, 5 },
      speciesIndex
    );

    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.subtract(bucketToSubtract))
      .withMessageContaining(c.toString())
      .withMessageContaining("5.0");
  }

  @Test
  void subtractionRejectsOverdrawingContentFromAnotherBucketRepresentation() {
    final Bucket bucket = BiomassBucket.create(
      new double[] { 10, 20, 0 },
      speciesIndex
    );
    final Bucket removed = Bucket.of(a, 11);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.subtract(removed))
      .withMessageContaining(a.toString())
      .withMessageContaining("10.0")
      .withMessageContaining("11.0");
  }
}
