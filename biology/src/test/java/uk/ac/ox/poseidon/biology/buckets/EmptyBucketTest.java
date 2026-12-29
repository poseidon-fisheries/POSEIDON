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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

class EmptyBucketTest {

  private final Species a = new Species("A", null, "A");

  @Test
  void basicQueriesReturnEmptyOrZero() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.getContent(a)).isEmpty();
    assertThat(empty.getKg(a)).isEqualTo(0.0);
    assertThat(empty.isEmpty()).isTrue();
    assertThat(empty.getTotalBiomass()).isEqualTo(Biomass.ZERO);
    assertThat(empty.getTotalBiomassInKg()).isZero();
    assertThat(empty.getContentBySpecies()).isEmpty();
    assertThat(empty.getSpecies()).isEmpty();
  }

  @Test
  void addReturnsOtherBucket() {
    final Bucket other = Bucket.of(Map.of(a, Biomass.ofKg(10.0)));
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.add(other)).isSameAs(other);
  }

  @Test
  void subtractEmptyFromEmptyIsNoOp() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.subtract(Bucket.empty())).isSameAs(empty);
  }

  @Test
  void subtractingNonEmptyFromEmptyThrowsNamingSpeciesAndAmount() {
    final Bucket empty = EmptyBucket.INSTANCE;
    final Bucket other = Bucket.of(Map.of(a, Biomass.ofKg(10.0)));
    assertThatThrownBy(() -> empty.subtract(other))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining(a.toString())
      .hasMessageContaining("10.0");
  }

  @Test
  void takePortionReturnsEmptyForValidProportionAndRefusesInvalid() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.takePortion(0.5)).isSameAs(empty);
    assertThatIllegalArgumentException()
      .isThrownBy(() -> empty.takePortion(1.5))
      .withMessageContaining("1.5");
    assertThatIllegalArgumentException()
      .isThrownBy(() -> empty.takePortion(Double.NaN))
      .withMessageContaining("NaN");
  }

  @Test
  void takePortionPerSpeciesChecksEveryProportionEvenWhenEmpty() {
    final Bucket empty = EmptyBucket.INSTANCE;
    final SpeciesIndexedDoubleArray invalidProportions =
      SpeciesIndexedDoubleArray.of(new double[] { 1.2 }, SpeciesIndex.of(a));
    assertThatIllegalArgumentException()
      .isThrownBy(() -> empty.takePortion(invalidProportions))
      .withMessageContaining(a.toString())
      .withMessageContaining("1.2");
  }

  @Test
  void averageWithEmptyReturnsEmpty() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.averageWith(empty, 0.25)).isSameAs(empty);
  }

  @Test
  void filterAndMapContentAreNoOps() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty.filter((species, content) -> true)).isSameAs(empty);
    assertThat(
      empty.mapContent((species, content) -> content.multiply(2.0))
    ).isSameAs(empty);
  }

  @Test
  void forEachAndForEachBiomassInKgAreNoOps() {
    final Bucket empty = EmptyBucket.INSTANCE;
    final boolean[] visited = { false };
    empty.forEach((species, content) -> visited[0] = true);
    empty.forEachBiomassInKg((species, value) -> visited[0] = true);
    assertThat(visited[0]).isFalse();
  }

  @Test
  void addContentBucketReturnsContentBucket() {
    final Bucket empty = EmptyBucket.INSTANCE;
    final Bucket contentBucket = ContentBucket.ofContentMap(
      Map.of(a, Biomass.ofKg(10.0))
    );
    assertThat(empty.add(contentBucket)).isSameAs(contentBucket);
  }

  @Test
  void equalsAndHashCodeAreContentBased() {
    final Bucket empty = EmptyBucket.INSTANCE;
    assertThat(empty).isEqualTo(EmptyBucket.INSTANCE);
    assertThat(empty.hashCode()).isEqualTo(
      empty.getContentBySpecies().hashCode()
    );
    assertThat(empty).isNotEqualTo(Bucket.of(Map.of(a, Biomass.ofKg(10.0))));
  }
}
