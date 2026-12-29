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

import com.google.common.collect.ImmutableSortedMap;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.ObjDoubleConsumer;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.species.Species;

/**
 * The shared, contentless {@link Bucket}, obtained from {@link Bucket#empty()}.
 * It is the only form with no fish in it, so the many operations that end up
 * with nothing left need not allocate.
 */
final class EmptyBucket extends Bucket {

  static final EmptyBucket INSTANCE = new EmptyBucket();

  private EmptyBucket() {}

  @Override
  public Optional<Content> getContent(final Species species) {
    return Optional.empty();
  }

  @Override
  public double getKg(final Species species) {
    return 0.0;
  }

  @Override
  public double getTotalBiomassInKg() {
    return 0.0;
  }

  @Override
  public ImmutableSortedMap<Species, Content> getContentBySpecies() {
    return ImmutableSortedMap.of();
  }

  @Override
  public void forEach(final BiConsumer<Species, Content> action) {
    // noop
  }

  @Override
  public void forEachBiomassInKg(final ObjDoubleConsumer<Species> action) {
    // noop
  }
}
