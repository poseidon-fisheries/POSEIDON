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

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.HashMap;
import java.util.Map;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;

/**
 * The default {@link BucketBuilder}: accumulates content in a plain map, then
 * picks the {@link Bucket} form that best suits it at {@link #build()} time —
 * {@link Bucket#empty()} if nothing has positive weight, {@link BiomassBucket}
 * when everything is {@link Biomass}, and {@link ContentBucket} otherwise.
 */
final class AdaptiveBucketBuilder implements BucketBuilder {

  private final Map<Species, Content> map = new HashMap<>();

  @Override
  public AdaptiveBucketBuilder add(final Bucket bucket) {
    checkNotNull(bucket, "bucket");
    bucket.forEach(this::add);
    return this;
  }

  @Override
  public AdaptiveBucketBuilder add(final Map<Species, Content> map) {
    checkNotNull(map, "map");
    map.forEach(this::add);
    return this;
  }

  @Override
  public AdaptiveBucketBuilder add(
    final Species species,
    final Content content
  ) {
    checkNotNull(species, "species");
    checkNotNull(content, "content");
    Bucket.checkContentAmountInKg(species, content);
    final Content existingContent = map.get(species);
    if (existingContent == null) {
      map.put(species, content);
    } else {
      try {
        final Content summedContent = existingContent.add(content);
        Bucket.checkContentAmountInKg(species, summedContent);
        map.put(species, summedContent);
      } catch (final IllegalArgumentException e) {
        if (
          existingContent instanceof final Biomass heldBiomass &&
          content instanceof final Biomass addedBiomass
        ) {
          final double sumInKg = heldBiomass.asKg() + addedBiomass.asKg();
          if (!Double.isFinite(sumInKg) || sumInKg < 0) {
            throw Bucket.cannotAddInvalidAmount(species, sumInKg);
          }
        }
        throw new IllegalArgumentException(
          "Cannot add for species %s: %s".formatted(species, e.getMessage()),
          e
        );
      }
    }
    return this;
  }

  @Override
  @SuppressWarnings("checkstyle:ReturnCount")
  public Bucket build() {
    boolean allBiomass = true;
    Map<Species, Content> positiveContentBySpecies = null;

    for (final var entry : map.entrySet()) {
      final Species species = entry.getKey();
      final Content content = entry.getValue();
      if (!(content.asKg() > 0.0)) continue;

      if (positiveContentBySpecies == null) {
        positiveContentBySpecies = new HashMap<>(map.size());
      }

      positiveContentBySpecies.put(species, content);
      allBiomass &= content instanceof Biomass;
    }

    if (positiveContentBySpecies == null) {
      return Bucket.empty();
    }

    return allBiomass
      ? BiomassBucket.ofContentMap(positiveContentBySpecies)
      : ContentBucket.ofContentMap(positiveContentBySpecies);
  }
}
