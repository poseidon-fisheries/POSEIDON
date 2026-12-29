/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

abstract class BucketTest {

  abstract Bucket newBucket(Map<Species, Double> map);

  private final Species a = new Species("A", null, "A");
  private final Species bA = new Species("B", "adult", "B");
  private final Species bJ = new Species("B", "juvenile", "B");
  private final Species c = new Species("C", null, "C");
  private final Species d = new Species("D", null, "D");

  @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
  private void assertContainsBiomass(
    final Optional<? extends Content> maybeContent,
    final double expectedKg
  ) {
    assertThat(maybeContent).hasValueSatisfying(content ->
      assertThat(content).isEqualTo(Biomass.ofKg(expectedKg))
    );
  }

  @Test
  void simpleBucketCreation() {
    final Bucket bucket = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    assertContainsBiomass(bucket.getContent(a), 100.0);
    assertContainsBiomass(bucket.getContent(bA), 200.0);
    assertContainsBiomass(bucket.getContent(bJ), 300.0);
    assertContainsBiomass(bucket.getContent(c), 400.0);
    assertThat(bucket.getContent(d)).isEmpty();
  }

  @Test
  void bucketCreationWithAZeroBiomassSpecies() {
    final Bucket bucket = newBucket(Map.of(a, 0.0, bA, 100.0, bJ, 200.0));
    assertThat(bucket.getContent(a)).isEmpty();
    assertContainsBiomass(bucket.getContent(bA), 100.0);
    assertContainsBiomass(bucket.getContent(bJ), 200.0);
    assertThat(bucket.getKg(a)).isEqualTo(0);
    assertThat(bucket.getKg(bA)).isEqualTo(100.0);
    assertThat(bucket.getKg(bJ)).isEqualTo(200.0);
  }

  @Test
  void simpleAddition() {
    final Bucket bucket1 = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final Bucket bucket2 = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final Bucket bucket3 = bucket1.add(bucket2);
    assertContainsBiomass(bucket3.getContent(a), 200.0);
    assertContainsBiomass(bucket3.getContent(bA), 400.0);
    assertContainsBiomass(bucket3.getContent(bJ), 600.0);
    assertContainsBiomass(bucket3.getContent(c), 800.0);
  }

  @Test
  void additionOfBucketsWithDifferentSpecies() {
    final Bucket bucket1 = newBucket(Map.of(a, 100.0, bA, 200.0));
    final Bucket bucket2 = newBucket(Map.of(bA, 200.0, bJ, 300.0));
    final Bucket bucket3 = bucket1.add(bucket2);
    assertContainsBiomass(bucket3.getContent(a), 100.0);
    assertContainsBiomass(bucket3.getContent(bA), 400.0);
    assertContainsBiomass(bucket3.getContent(bJ), 300.0);
  }

  @Test
  void additionIsCommutative() {
    final Bucket bucket1 = newBucket(Map.of(a, 100.0, bA, 200.0));
    final Bucket bucket2 = newBucket(Map.of(bA, 50.0, c, 300.0));
    assertThat(bucket1.add(bucket2).getContentBySpecies()).isEqualTo(
      bucket2.add(bucket1).getContentBySpecies()
    );
  }

  @Test
  void additionIsAssociative() {
    final Bucket bucket1 = newBucket(Map.of(a, 100.0, bA, 200.0));
    final Bucket bucket2 = newBucket(Map.of(bA, 50.0, c, 300.0));
    final Bucket bucket3 = newBucket(Map.of(a, 25.0, d, 75.0));
    assertThat(
      bucket1.add(bucket2).add(bucket3).getContentBySpecies()
    ).isEqualTo(bucket1.add(bucket2.add(bucket3)).getContentBySpecies());
  }

  @Test
  void addingEmptyBucketReturnsThisSameInstance() {
    final Bucket bucket = newBucket(Map.of(a, 100.0, bA, 200.0));
    assertThat(bucket.add(Bucket.empty())).isSameAs(bucket);
  }

  @Test
  void missingSpeciesRemainsEmptyAfterAddition() {
    final Bucket bucket1 = newBucket(Map.of(a, 100.0, bA, 200.0));
    final Bucket bucket2 = newBucket(Map.of(bA, 200.0, bJ, 300.0));
    final Bucket bucket3 = bucket1.add(bucket2);
    assertThat(bucket3.getContent(d)).isEmpty();
    assertThat(bucket3.getKg(d)).isEqualTo(0.0);
  }

  @Test
  void subtractionToZeroReturnsBucketEmpty() {
    final Bucket bucket1 = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final Bucket bucket2 = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final Bucket bucket3 = bucket1.subtract(bucket2);
    assertThat(bucket3).isSameAs(Bucket.empty());
  }

  @Test
  void subtractingPartOfOneSpeciesLeavesAnotherUntouched() {
    final Bucket bucket = newBucket(Map.of(a, 10.0, bA, 5.0));
    final Bucket bucketToSubtract = newBucket(Map.of(a, 4.0));

    final Bucket remainder = bucket.subtract(bucketToSubtract);

    assertThat(remainder.getKg(a)).isEqualTo(6.0);
    assertThat(remainder.getKg(bA)).isEqualTo(5.0);
    assertThat(remainder.getSpecies()).containsExactly(a, bA);
  }

  @Test
  void subtractingEmptyBucketIsNoOp() {
    final Bucket bucket = newBucket(Map.of(a, 100.0, bA, 200.0));
    assertThat(bucket.subtract(Bucket.empty())).isSameAs(bucket);
  }

  @Test
  void subtractingAbsentSpeciesThrowsNamingSpeciesAndAmount() {
    final Bucket bucket = newBucket(Map.of(a, 100.0));
    final Bucket absentSpeciesBucket = newBucket(Map.of(bA, 10.0));

    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.subtract(absentSpeciesBucket))
      .withMessageContaining(bA.toString())
      .withMessageContaining("10.0");
  }

  @Test
  void subtractingMoreThanAvailableThrowsNamingSpeciesAndBothAmounts() {
    final Bucket bucket1 = newBucket(Map.of(a, 100.0));
    final Bucket bucket2 = newBucket(Map.of(a, 200.0));
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket1.subtract(bucket2))
      .withMessageContaining(a.toString())
      .withMessageContaining("100.0")
      .withMessageContaining("200.0");
  }

  @Test
  void takePortionScalesEverySpeciesAndRefusesInvalidProportions() {
    final Bucket bucket = newBucket(Map.of(a, 100.0, bA, 50.0));

    final Bucket portion = bucket.takePortion(0.25);

    assertThat(portion.getKg(a)).isEqualTo(25.0);
    assertThat(portion.getKg(bA)).isEqualTo(12.5);
    assertThat(bucket.takePortion(0.0)).isSameAs(Bucket.empty());
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.takePortion(-0.1))
      .withMessageContaining("-0.1");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.takePortion(1.1))
      .withMessageContaining("1.1");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.takePortion(Double.NaN))
      .withMessageContaining("NaN");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.takePortion(Double.POSITIVE_INFINITY))
      .withMessageContaining("Infinity");
  }

  @Test
  void takePortionPerSpeciesOmitsMissingSpeciesAndChecksUnheldProportions() {
    final Bucket bucket = newBucket(Map.of(a, 100.0, bA, 50.0, c, 20.0));
    final SpeciesIndexedDoubleArray proportions = SpeciesIndexedDoubleArray.of(
      new double[] { 0.5, 0.2 },
      SpeciesIndex.of(a, c)
    );

    final Bucket portion = bucket.takePortion(proportions);

    assertThat(portion.getSpecies()).containsExactly(a, c);
    assertThat(portion.getKg(a)).isEqualTo(50.0);
    assertThat(portion.getKg(c)).isEqualTo(4.0);

    final SpeciesIndexedDoubleArray invalidUnheldProportions =
      SpeciesIndexedDoubleArray.of(
        new double[] { 0.5, 1.5 },
        SpeciesIndex.of(a, d)
      );
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket.takePortion(invalidUnheldProportions))
      .withMessageContaining(d.toString())
      .withMessageContaining("1.5");
  }

  @Test
  void averageWithAppliesProportionToOtherBucket() {
    final Bucket bucket1 = newBucket(Map.of(a, 10.0, bA, 20.0));
    final Bucket bucket2 = newBucket(Map.of(a, 2.0, c, 8.0));

    final Bucket averagedBucket = bucket1.averageWith(bucket2, 0.25);

    assertThat(averagedBucket.getKg(a)).isEqualTo(10.0 * 0.75 + 2.0 * 0.25);
    assertThat(averagedBucket.getKg(bA)).isEqualTo(20.0 * 0.75);
    assertThat(averagedBucket.getKg(c)).isEqualTo(8.0 * 0.25);
  }

  @Test
  void averageWithRefusesInvalidProportionsWithMessage() {
    final Bucket bucket1 = newBucket(Map.of(a, 10.0));
    final Bucket bucket2 = newBucket(Map.of(a, 5.0));

    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket1.averageWith(bucket2, -0.1))
      .withMessageContaining("-0.1");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket1.averageWith(bucket2, 1.2))
      .withMessageContaining("1.2");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket1.averageWith(bucket2, Double.NaN))
      .withMessageContaining("NaN");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> bucket1.averageWith(bucket2, Double.POSITIVE_INFINITY))
      .withMessageContaining("Infinity");
  }

  @Test
  void filterKeepsOnlyMatchingSpecies() {
    final Bucket bucket = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final Bucket keptBucket = bucket.filter(
      (species, content) -> species.getLifeStage() == null
    );
    assertThat(keptBucket.getSpecies()).containsExactly(a, c);
    assertThat(bucket.filter((_, _) -> false)).isSameAs(Bucket.empty());
  }

  @Test
  void mapContent() {
    final Bucket bucket = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    final var newBucket = bucket.mapContent((species, content) ->
      content.multiply(2.0)
    );
    assertContainsBiomass(newBucket.getContent(a), 200.0);
    assertContainsBiomass(newBucket.getContent(bA), 400.0);
    assertContainsBiomass(newBucket.getContent(bJ), 600.0);
    assertContainsBiomass(newBucket.getContent(c), 800.0);
  }

  @Test
  void isEmpty() {
    final Bucket b1 = newBucket(Map.of());
    assertThat(b1.isEmpty()).isTrue();
    final Bucket b2 = newBucket(Map.of(a, 0.0));
    assertThat(b2.isEmpty()).isTrue();
    final Bucket b3 = newBucket(Map.of(a, 100.0));
    assertThat(b3.isEmpty()).isFalse();
  }

  @Test
  void getTotalBiomassAndGetTotalBiomassInKg() {
    final Bucket bucket = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    assertThat(bucket.getTotalBiomass()).isEqualTo(Biomass.ofKg(1000.0));
    assertThat(bucket.getTotalBiomassInKg()).isEqualTo(1000.0);
  }

  @Test
  void getContentBySpeciesAndGetSpeciesAndIterationsAreSorted() {
    final Bucket bucket = newBucket(
      Map.of(c, 400.0, bJ, 300.0, a, 100.0, bA, 200.0)
    );
    final List<Species> expectedOrder = List.of(a, bA, bJ, c);
    assertThat(bucket.getContentBySpecies().keySet()).containsExactlyElementsOf(
      expectedOrder
    );
    assertThat(bucket.getSpecies()).containsExactlyElementsOf(expectedOrder);

    final List<Species> forEachOrder = new ArrayList<>();
    bucket.forEach((species, _) -> forEachOrder.add(species));
    assertThat(forEachOrder).containsExactlyElementsOf(expectedOrder);

    final List<Species> forEachBiomassOrder = new ArrayList<>();
    bucket.forEachBiomassInKg((species, _) -> forEachBiomassOrder.add(species));
    assertThat(forEachBiomassOrder).containsExactlyElementsOf(expectedOrder);
  }

  @Test
  void forEachSkipsZeroBiomassSpecies() {
    final Bucket bucket = newBucket(Map.of(a, 0.0, bA, 100.0, bJ, 200.0));
    final List<Species> visited = new ArrayList<>();
    bucket.forEach((species, content) -> visited.add(species));
    assertThat(visited).containsExactly(bA, bJ);
  }

  @Test
  void forEachBiomassInKgSkipsZeroBiomassSpecies() {
    final Bucket bucket = newBucket(Map.of(a, 0.0, bA, 100.0, bJ, 200.0));
    final List<Species> visited = new ArrayList<>();
    bucket.forEachBiomassInKg((species, value) -> visited.add(species));
    assertThat(visited).containsExactly(bA, bJ);
  }

  @Test
  void hashCodeMatchesGetContentBySpeciesHashCode() {
    final Bucket bucket = newBucket(
      Map.of(a, 100.0, bA, 200.0, bJ, 300.0, c, 400.0)
    );
    assertThat(bucket.hashCode()).isEqualTo(
      bucket.getContentBySpecies().hashCode()
    );
  }

  @Test
  void equalBucketsFromDifferentImplementationsCompareEqual() {
    final Map<Species, Double> map = Map.of(
      a,
      100.0,
      bA,
      200.0,
      bJ,
      300.0,
      c,
      400.0
    );
    final Bucket bucket = newBucket(map);
    final Bucket bucketFromFactory = Bucket.of(
      map
        .entrySet()
        .stream()
        .collect(
          toMap(Map.Entry::getKey, e -> (Content) Biomass.ofKg(e.getValue()))
        )
    );
    assertThat(bucket).isEqualTo(bucketFromFactory);
    assertThat(bucket.hashCode()).isEqualTo(bucketFromFactory.hashCode());
  }

  @Test
  void singleSpeciesBucketsFromDifferentImplementationsCompareEqual() {
    final Bucket bucket = newBucket(Map.of(a, 100.0));
    final Bucket singleSpeciesBucket = Bucket.of(a, 100.0);
    assertThat(bucket).isEqualTo(singleSpeciesBucket);
    assertThat(bucket.hashCode()).isEqualTo(singleSpeciesBucket.hashCode());
  }

  @Test
  void emptyBucketsFromDifferentImplementationsCompareEqual() {
    final Bucket bucket = newBucket(Map.of());
    assertThat(bucket).isSameAs(Bucket.empty());
    assertThat(bucket.hashCode()).isEqualTo(Bucket.empty().hashCode());
  }

  @Test
  void creationRejectsNaNAndInfinityAndNegative() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> newBucket(Map.of(a, Double.NaN)))
      .withMessageContaining(a.toString())
      .withMessageContaining("NaN");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> newBucket(Map.of(a, Double.POSITIVE_INFINITY)))
      .withMessageContaining(a.toString())
      .withMessageContaining("Infinity");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> newBucket(Map.of(a, -5.0)))
      .withMessageContaining(a.toString())
      .withMessageContaining("-5.0");
  }

  @Test
  void getSpeciesReturnsUnmodifiableSortedSet() {
    final Bucket bucket = newBucket(Map.of(c, 3.0, a, 1.0, bA, 2.0));
    final Set<Species> species = bucket.getSpecies();
    assertThat(species).containsExactly(a, bA, c);
  }
}
