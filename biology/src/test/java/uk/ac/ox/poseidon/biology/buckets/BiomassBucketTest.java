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
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

class BiomassBucketTest extends BucketTest {

  private final Species a = new Species("A", null, "A");
  private final Species b = new Species("B", null, "B");
  private final Species c = new Species("C", null, "C");

  @Override
  Bucket newBucket(final Map<Species, Double> map) {
    return BiomassBucket.ofBiomassMap(map);
  }

  @Test
  void ofContentMapCreatesBiomassBucket() {
    final Map<Species, Content> map = Map.of(
      a,
      Biomass.ofKg(10.0),
      b,
      Biomass.ofKg(20.0)
    );

    final Bucket bucket = BiomassBucket.ofContentMap(map);

    assertThat(bucket).isInstanceOf(BiomassBucket.class);
    assertThat(bucket.getKg(a)).isEqualTo(10.0);
    assertThat(bucket.getKg(b)).isEqualTo(20.0);
    assertThat(bucket.getSpecies()).containsExactly(a, b);
  }

  @Test
  void addBiomassBucketsWithDifferentIndexesMergesAllSpecies() {
    final Bucket first = BiomassBucket.ofBiomassMap(Map.of(a, 10.0, b, 5.0));
    final Bucket second = BiomassBucket.ofBiomassMap(Map.of(b, 3.0, c, 7.0));

    final Bucket sum = first.add(second);

    assertThat(sum.getSpecies()).containsExactly(a, b, c);
    assertThat(sum.getKg(a)).isEqualTo(10.0);
    assertThat(sum.getKg(b)).isEqualTo(8.0);
    assertThat(sum.getKg(c)).isEqualTo(7.0);
  }

  @Test
  void addOverflowThrowsSameMessageOnFastAndGeneralPaths() {
    final SpeciesIndex index = SpeciesIndex.of(a);
    final Bucket fastBucket = Bucket.of(
      new double[] { Double.MAX_VALUE },
      index
    );
    final Bucket generalBucket = ContentBucket.ofBiomassMap(
      Map.of(a, Double.MAX_VALUE)
    );

    final IllegalArgumentException fastException = assertThrows(
      IllegalArgumentException.class,
      () -> fastBucket.add(fastBucket)
    );
    final IllegalArgumentException generalException = assertThrows(
      IllegalArgumentException.class,
      () -> generalBucket.add(generalBucket)
    );
    assertThat(fastException.getMessage())
      .isEqualTo(generalException.getMessage())
      .contains(a.toString())
      .contains("Infinity");
  }

  @Test
  void addContentBucketMergesCorrectly() {
    final Bucket biomassBucket = newBucket(Map.of(a, 10.0));
    final Bucket contentBucket = ContentBucket.ofContentMap(
      Map.of(a, Biomass.ofKg(5.0), b, Biomass.ofKg(3.0))
    );

    final Bucket result = biomassBucket.add(contentBucket);

    assertThat(result.getKg(a)).isEqualTo(15.0);
    assertThat(result.getKg(b)).isEqualTo(3.0);
  }

  @Test
  void subtractContentBucketSubtractsCorrectly() {
    final Bucket biomassBucket = newBucket(Map.of(a, 10.0, b, 5.0));
    final Bucket contentBucket = ContentBucket.ofContentMap(
      Map.of(a, Biomass.ofKg(3.0))
    );

    final Bucket result = biomassBucket.subtract(contentBucket);

    assertThat(result.getKg(a)).isEqualTo(7.0);
    assertThat(result.getKg(b)).isEqualTo(5.0);
  }

  @Test
  void operationsKeepSpeciesIndexWhereSpecified() {
    final SpeciesIndex index = SpeciesIndex.of(a, b, c);
    final BiomassBucket bucket = (BiomassBucket) Bucket.of(
      new double[] { 10.0, 0.0, 20.0 },
      index
    );
    final BiomassBucket otherSameIndex = (BiomassBucket) Bucket.of(
      new double[] { 4.0, 6.0, 0.0 },
      index
    );
    final SpeciesIndexedDoubleArray differentIndexProportions =
      SpeciesIndexedDoubleArray.of(new double[] { 0.5 }, SpeciesIndex.of(a));

    assertThat(
      ((BiomassBucket) bucket.takePortion(0.5)).getSpeciesIndex()
    ).isSameAs(index);
    assertThat(
      (
        (BiomassBucket) bucket.takePortion(differentIndexProportions)
      ).getSpeciesIndex()
    ).isSameAs(index);
    assertThat(
      (
        (BiomassBucket) bucket.filter((species, _) -> species.equals(a))
      ).getSpeciesIndex()
    ).isSameAs(index);
    assertThat(
      (
        (BiomassBucket) bucket.averageWith(otherSameIndex, 0.25)
      ).getSpeciesIndex()
    ).isSameAs(index);
    assertThat(
      (
        (BiomassBucket) bucket.averageWith(Bucket.empty(), 0.25)
      ).getSpeciesIndex()
    ).isSameAs(index);
    assertThat(
      (
        (BiomassBucket) Bucket.empty().averageWith(bucket, 0.25)
      ).getSpeciesIndex()
    ).isSameAs(index);
  }
}
