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

class BucketFactoryTest {

  private final Species a = new Species("A", null, "A");
  private final Species b = new Species("B", null, "B");

  @Test
  void ofSpeciesAndPositiveBiomassReturnsBiomassBucket() {
    final Bucket bucket = Bucket.of(a, 10.0);
    assertThat(bucket).isInstanceOf(BiomassBucket.class);
    assertThat(bucket.getContent(a)).hasValueSatisfying(content ->
      assertThat(content).isEqualTo(Biomass.ofKg(10.0))
    );
  }

  @Test
  void buildingFromNothingOrZerosReturnsEmptyBucketByEveryRoute() {
    final SpeciesIndex index = SpeciesIndex.of(a, b);
    assertThat(Bucket.of(a, 0.0)).isSameAs(Bucket.empty());
    assertThat(Bucket.of(a, Biomass.ZERO)).isSameAs(Bucket.empty());
    assertThat(Bucket.of(Map.of())).isSameAs(Bucket.empty());
    assertThat(Bucket.of(Map.of(a, Biomass.ZERO))).isSameAs(Bucket.empty());
    assertThat(Bucket.newBuilder().build()).isSameAs(Bucket.empty());
    assertThat(Bucket.of(new double[] {}, SpeciesIndex.of())).isSameAs(
      Bucket.empty()
    );
    assertThat(Bucket.of(new double[] { 0.0, 0.0 }, index)).isSameAs(
      Bucket.empty()
    );
    assertThat(BiomassBucket.create(new double[] { 0.0, 0.0 }, index)).isSameAs(
      Bucket.empty()
    );
    assertThat(BiomassBucket.ofBiomassMap(Map.of())).isSameAs(Bucket.empty());
    assertThat(BiomassBucket.ofBiomassMap(Map.of(a, 0.0))).isSameAs(
      Bucket.empty()
    );
    assertThat(BiomassBucket.ofContentMap(Map.of())).isSameAs(Bucket.empty());
    assertThat(BiomassBucket.ofContentMap(Map.of(a, Biomass.ZERO))).isSameAs(
      Bucket.empty()
    );
    assertThat(ContentBucket.ofBiomassMap(Map.of())).isSameAs(Bucket.empty());
    assertThat(ContentBucket.ofBiomassMap(Map.of(a, 0.0))).isSameAs(
      Bucket.empty()
    );
    assertThat(ContentBucket.ofContentMap(Map.of())).isSameAs(Bucket.empty());
    assertThat(ContentBucket.ofContentMap(Map.of(a, Biomass.ZERO))).isSameAs(
      Bucket.empty()
    );
  }

  @Test
  void ofSpeciesRefusesNaNInfinityAndNegativeNamingSpeciesAndAmount() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> Bucket.of(a, Double.NaN))
      .withMessageContaining(a.toString())
      .withMessageContaining("NaN");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> Bucket.of(a, Double.POSITIVE_INFINITY))
      .withMessageContaining(a.toString())
      .withMessageContaining("Infinity");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> Bucket.of(a, -1.0))
      .withMessageContaining(a.toString())
      .withMessageContaining("-1.0");
  }

  @Test
  void ofArrayRefusesNaNInfinityAndNegativeNamingSpeciesAndAmount() {
    final SpeciesIndex index = SpeciesIndex.of(a, b);
    assertThatIllegalArgumentException()
      .isThrownBy(() -> Bucket.of(new double[] { 1.0, Double.NaN }, index))
      .withMessageContaining(b.toString())
      .withMessageContaining("NaN");
    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        Bucket.of(new double[] { Double.POSITIVE_INFINITY, 1.0 }, index)
      )
      .withMessageContaining(a.toString())
      .withMessageContaining("Infinity");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> Bucket.of(new double[] { 1.0, -2.5 }, index))
      .withMessageContaining(b.toString())
      .withMessageContaining("-2.5");
  }

  @Test
  void ofSpeciesAndContentFiltersEmptyContent() {
    final Content emptyContent = new Content() {
      @Override
      public Content add(final Content content) {
        return content;
      }

      @Override
      public Content subtract(final Content content) {
        return this;
      }

      @Override
      public Content takePortion(final double proportion) {
        return this;
      }

      @Override
      public Content multiply(final double factor) {
        return this;
      }

      @Override
      public boolean isEmpty() {
        return true;
      }

      @Override
      public Biomass asBiomass() {
        return Biomass.ZERO;
      }
    };
    assertThat(Bucket.of(a, emptyContent)).isSameAs(Bucket.empty());
  }

  @Test
  void ofSpeciesAndNonEmptyContentReturnsBucket() {
    final Bucket bucket = Bucket.of(a, Biomass.ofKg(5.0));
    assertThat(bucket.getKg(a)).isEqualTo(5.0);
  }
}
