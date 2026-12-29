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

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

class ContentBucketTest extends BucketTest {

  private final Species speciesA = new Species("A", null, "A");
  private final Species speciesB = new Species("B", null, "B");

  @Override
  Bucket newBucket(final Map<Species, Double> map) {
    return ContentBucket.ofBiomassMap(map);
  }

  @Test
  void addReturnsBiomassBucketWhenAllBiomass() {
    final Bucket bucketA = newBucket(Map.of(speciesA, 3.0));
    final Bucket bucketB = newBucket(Map.of(speciesB, 5.0));

    final Bucket result = bucketA.add(bucketB);

    assertThat(result).isInstanceOf(BiomassBucket.class);
    assertThat(result.getKg(speciesA)).isEqualTo(3.0);
    assertThat(result.getKg(speciesB)).isEqualTo(5.0);
  }

  @Test
  void addReturnsEmptyBucketWhenAllEntriesEmpty() {
    final Bucket bucketA = newBucket(Map.of(speciesA, 0.0));
    final Bucket bucketB = newBucket(Map.of(speciesA, 0.0));

    final Bucket result = bucketA.add(bucketB);

    assertThat(result).isSameAs(Bucket.empty());
  }

  @Test
  void addWithEmptyBucketReturnsSameBucket() {
    final Bucket bucket = newBucket(Map.of(speciesA, 3.0));

    final Bucket result = bucket.add(Bucket.empty());

    assertThat(result).isSameAs(bucket);
  }

  @Test
  void addingAgedFishToBiomassBucketWithDifferentSpeciesKeepsAges() {
    final Bucket biomassBucket = Bucket.of(speciesA, 10.0);
    final AgedBiomass agedBiomass = new AgedBiomass(4.0, 6.0);
    final Bucket agedBucket = Bucket.of(speciesB, agedBiomass);

    final Bucket combinedBucket = biomassBucket.add(agedBucket);

    assertThat(combinedBucket).isInstanceOf(ContentBucket.class);
    assertThat(combinedBucket.getContent(speciesA).orElseThrow()).isEqualTo(
      Biomass.ofKg(10.0)
    );
    assertThat(combinedBucket.getContent(speciesB).orElseThrow()).isEqualTo(
      agedBiomass
    );
  }

  @Test
  void combiningAgedFishWithPlainBiomassOfSameSpeciesIsRefused() {
    final Bucket agedBucket = Bucket.of(speciesA, new AgedBiomass(4.0, 6.0));
    final Bucket biomassBucket = Bucket.of(speciesA, 5.0);

    assertThatIllegalArgumentException()
      .isThrownBy(() -> agedBucket.add(biomassBucket))
      .withMessageContaining(speciesA.toString());
    assertThatIllegalArgumentException()
      .isThrownBy(() -> biomassBucket.add(agedBucket))
      .withMessageContaining(speciesA.toString());
    assertThatIllegalArgumentException()
      .isThrownBy(() -> agedBucket.subtract(biomassBucket))
      .withMessageContaining(speciesA.toString());
    assertThatIllegalArgumentException()
      .isThrownBy(() -> agedBucket.averageWith(biomassBucket, 0.5))
      .withMessageContaining(speciesA.toString());
  }

  @Test
  void agedFishKeepsAgesThroughAllBucketOperations() {
    final Bucket first = Bucket.of(speciesA, new AgedBiomass(10.0, 20.0));
    final Bucket second = Bucket.of(speciesA, new AgedBiomass(4.0, 6.0));

    assertThat(first.add(second).getContent(speciesA).orElseThrow()).isEqualTo(
      new AgedBiomass(14.0, 26.0)
    );
    assertThat(
      first.subtract(second).getContent(speciesA).orElseThrow()
    ).isEqualTo(new AgedBiomass(6.0, 14.0));
    assertThat(
      first.takePortion(0.5).getContent(speciesA).orElseThrow()
    ).isEqualTo(new AgedBiomass(5.0, 10.0));
    assertThat(
      first
        .takePortion(
          SpeciesIndexedDoubleArray.of(
            new double[] { 0.25 },
            SpeciesIndex.of(speciesA)
          )
        )
        .getContent(speciesA)
        .orElseThrow()
    ).isEqualTo(new AgedBiomass(2.5, 5.0));
    assertThat(
      first.averageWith(second, 0.25).getContent(speciesA).orElseThrow()
    ).isEqualTo(new AgedBiomass(8.5, 16.5));
    assertThat(
      first
        .filter((_, content) -> content.asKg() > 10.0)
        .getContent(speciesA)
        .orElseThrow()
    ).isEqualTo(new AgedBiomass(10.0, 20.0));
  }

  @Test
  void wholeFishGivesWholeFishFromTakePortionAndFractionalFromAverageWith() {
    final Bucket first = Bucket.of(speciesA, new WholeFishCount(10, 2.0));
    final Bucket second = Bucket.of(speciesA, new WholeFishCount(4, 2.0));

    assertThat(
      first.takePortion(0.25).getContent(speciesA).orElseThrow()
    ).isEqualTo(new WholeFishCount(2, 2.0));
    assertThat(
      first.averageWith(second, 0.5).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(7.0, 2.0));
    assertThat(
      first.averageWith(second, 0.0).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(10.0, 2.0));
    assertThat(
      first.averageWith(second, 1.0).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(4.0, 2.0));
    assertThat(
      first.averageWith(Bucket.empty(), 0.0).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(10.0, 2.0));
    assertThat(
      Bucket.empty().averageWith(first, 1.0).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(10.0, 2.0));
    assertThat(
      first.averageWith(Bucket.empty(), 0.25).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(7.5, 2.0));
    assertThat(
      Bucket.empty().averageWith(first, 0.25).getContent(speciesA).orElseThrow()
    ).isEqualTo(new FractionalFishCount(2.5, 2.0));
    assertThat(first.averageWith(Bucket.empty(), 1.0)).isSameAs(Bucket.empty());
    assertThat(Bucket.empty().averageWith(first, 0.0)).isSameAs(Bucket.empty());
  }

  @Test
  void getTotalBiomassWithNonBiomassContent() {
    final Bucket bucket = ContentBucket.ofContentMap(
      Map.of(speciesA, new AgedBiomass(4.0, 6.0))
    );

    assertThat(bucket.getTotalBiomass()).isEqualTo(Biomass.ofKg(10.0));
  }

  private record AgedBiomass(
    double youngKg,
    double adultKg
  ) implements Content {
    @Override
    public Content add(final Content content) {
      if (!(content instanceof final AgedBiomass other)) {
        throw new IllegalArgumentException(
          "Cannot add %s to AgedBiomass".formatted(
            content.getClass().getSimpleName()
          )
        );
      }
      return new AgedBiomass(youngKg + other.youngKg, adultKg + other.adultKg);
    }

    @Override
    public Content subtract(final Content content) {
      if (!(content instanceof final AgedBiomass other)) {
        throw new IllegalArgumentException(
          "Cannot subtract %s from AgedBiomass".formatted(
            content.getClass().getSimpleName()
          )
        );
      }
      if (other.youngKg > youngKg || other.adultKg > adultKg) {
        throw new IllegalArgumentException("Insufficient aged biomass");
      }
      return new AgedBiomass(youngKg - other.youngKg, adultKg - other.adultKg);
    }

    @Override
    public Content takePortion(final double proportion) {
      return new AgedBiomass(youngKg * proportion, adultKg * proportion);
    }

    @Override
    public Content multiply(final double factor) {
      return new AgedBiomass(youngKg * factor, adultKg * factor);
    }

    @Override
    public boolean isEmpty() {
      return asKg() == 0.0;
    }

    @Override
    public Biomass asBiomass() {
      return Biomass.ofKg(youngKg + adultKg);
    }
  }

  private record WholeFishCount(
    int count,
    double kgPerFish
  ) implements Content {
    @Override
    public Content add(final Content content) {
      if (!(content instanceof final WholeFishCount other)) {
        throw new IllegalArgumentException("Incompatible content");
      }
      if (Double.compare(kgPerFish, other.kgPerFish) != 0) {
        throw new IllegalArgumentException("Mismatched weight per fish");
      }
      return new WholeFishCount(count + other.count, kgPerFish);
    }

    @Override
    public Content subtract(final Content content) {
      if (!(content instanceof final WholeFishCount other)) {
        throw new IllegalArgumentException("Incompatible content");
      }
      if (other.count > count) {
        throw new IllegalArgumentException("Insufficient fish count");
      }
      return new WholeFishCount(count - other.count, kgPerFish);
    }

    @Override
    public Content takePortion(final double proportion) {
      return new WholeFishCount(
        (int) Math.floor(count * proportion),
        kgPerFish
      );
    }

    @Override
    public Content multiply(final double factor) {
      return new FractionalFishCount(count * factor, kgPerFish);
    }

    @Override
    public boolean isEmpty() {
      return count == 0;
    }

    @Override
    public Biomass asBiomass() {
      return Biomass.ofKg(count * kgPerFish);
    }
  }

  private record FractionalFishCount(
    double count,
    double kgPerFish
  ) implements Content {
    @Override
    public Content add(final Content content) {
      if (!(content instanceof final FractionalFishCount other)) {
        throw new IllegalArgumentException("Incompatible content");
      }
      if (Double.compare(kgPerFish, other.kgPerFish) != 0) {
        throw new IllegalArgumentException("Mismatched weight per fish");
      }
      return new FractionalFishCount(count + other.count, kgPerFish);
    }

    @Override
    public Content subtract(final Content content) {
      if (!(content instanceof final FractionalFishCount other)) {
        throw new IllegalArgumentException("Incompatible content");
      }
      if (other.count > count) {
        throw new IllegalArgumentException("Insufficient fish count");
      }
      return new FractionalFishCount(count - other.count, kgPerFish);
    }

    @Override
    public Content takePortion(final double proportion) {
      return new FractionalFishCount(count * proportion, kgPerFish);
    }

    @Override
    public Content multiply(final double factor) {
      return new FractionalFishCount(count * factor, kgPerFish);
    }

    @Override
    public boolean isEmpty() {
      return count == 0.0;
    }

    @Override
    public Biomass asBiomass() {
      return Biomass.ofKg(count * kgPerFish);
    }
  }
}
