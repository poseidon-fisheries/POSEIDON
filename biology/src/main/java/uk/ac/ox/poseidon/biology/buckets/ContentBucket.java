/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.collect.ImmutableSortedMap;
import java.util.Map;
import java.util.Map.Entry;
import lombok.Getter;
import lombok.ToString;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;

/**
 * The general-purpose {@link Bucket}, holding arbitrary {@link Content} per
 * species in a map sorted by species, so that it iterates in the same order
 * however it was built, whatever the species' hash codes. Always holds at least
 * one species with positive weight; uses {@link Bucket}'s general operations
 * and readings.
 */
@Getter
@ToString
final class ContentBucket extends Bucket {

  private final ImmutableSortedMap<Species, Content> contentBySpecies;

  private ContentBucket(
    final ImmutableSortedMap<Species, Content> contentBySpecies
  ) {
    this.contentBySpecies = contentBySpecies;
  }

  /**
   * @return a bucket holding {@code contentBySpecies}'s entries with positive
   *         weight, or {@link Bucket#empty()} if there are none
   * @throws IllegalArgumentException if any entry's weight is {@code NaN},
   *                                  infinite or negative
   */
  static Bucket ofContentMap(final Map<Species, Content> contentBySpecies) {
    checkNotNull(contentBySpecies, "contentBySpecies");
    final ImmutableSortedMap.Builder<Species, Content> builder =
      ImmutableSortedMap.naturalOrder();
    boolean hasFish = false;
    for (final Entry<Species, Content> entry : contentBySpecies.entrySet()) {
      final Species species = checkNotNull(entry.getKey(), "species");
      final Content content = checkNotNull(entry.getValue(), "content");
      checkContentAmountInKg(species, content);
      final double amountInKg = content.asKg();
      if (amountInKg > 0.0) {
        builder.put(species, content);
        hasFish = true;
      }
    }
    return hasFish ? new ContentBucket(builder.buildOrThrow()) : empty();
  }

  /**
   * @return a bucket holding {@code biomassInKgBySpecies}'s positive entries,
   *         or {@link Bucket#empty()} if there are none. Exists so the bucket
   *         tests can build a {@code ContentBucket} directly.
   * @throws IllegalArgumentException if any entry is {@code NaN}, infinite or
   *                                  negative
   */
  static Bucket ofBiomassMap(final Map<Species, Double> biomassInKgBySpecies) {
    checkNotNull(biomassInKgBySpecies, "biomassInKgBySpecies");
    final ImmutableSortedMap.Builder<Species, Content> builder =
      ImmutableSortedMap.naturalOrder();
    boolean hasFish = false;
    for (final Entry<Species, Double> entry : biomassInKgBySpecies.entrySet()) {
      final Species species = checkNotNull(entry.getKey(), "species");
      final Double amountInKg = checkNotNull(entry.getValue(), "biomassInKg");
      checkAmountInKg(species, amountInKg);
      if (amountInKg > 0.0) {
        builder.put(species, Biomass.ofKg(amountInKg));
        hasFish = true;
      }
    }
    return hasFish ? new ContentBucket(builder.buildOrThrow()) : empty();
  }
}
