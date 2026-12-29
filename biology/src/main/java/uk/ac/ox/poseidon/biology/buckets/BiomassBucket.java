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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PRIVATE;

import com.google.common.collect.ImmutableSortedMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.ObjDoubleConsumer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexed;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;
import uk.ac.ox.poseidon.core.utils.DoubleIntConsumer;

/**
 * A {@link Bucket} holding one or more species' {@link Biomass} as a flat
 * {@code double} array indexed by a shared {@link SpeciesIndex}, which lets it
 * add, subtract, average, filter and take portions without boxing or map
 * lookups on the fast path. An absent species holds zero, so a bucket's index
 * may be wider than the species it holds, and an instance always holds at least one species with positive biomass. {@link #getContentBySpecies()} and
 * {@link #getSpecies()} report only the present species, in sorted order.
 */
@ToString
@RequiredArgsConstructor(access = PRIVATE)
final class BiomassBucket extends Bucket implements SpeciesIndexed {

  private static boolean isPositive(final double biomassInKg) {
    return biomassInKg > 0.0;
  }

  private final double[] biomassesInKg;

  @Getter
  private final SpeciesIndex speciesIndex;

  @Getter(lazy = true)
  private final ImmutableSortedMap<Species, Content> contentBySpecies =
    buildContentBySpecies();

  private ImmutableSortedMap<Species, Content> buildContentBySpecies() {
    final ImmutableSortedMap.Builder<Species, Content> builder =
      ImmutableSortedMap.naturalOrder();
    for (int i = 0; i < biomassesInKg.length; i++) {
      if (isPositive(biomassesInKg[i])) {
        builder.put(speciesIndex.speciesAt(i), Biomass.ofKg(biomassesInKg[i]));
      }
    }
    return builder.buildOrThrow();
  }

  /**
   * @return a bucket over a fresh index of {@code contentBySpecies}'s species,
   *         or {@link Bucket#empty()} if none has positive weight
   */
  static Bucket ofContentMap(final Map<Species, Content> contentBySpecies) {
    checkNotNull(contentBySpecies, "contentBySpecies");
    final Bucket bucket;
    if (contentBySpecies.isEmpty()) {
      bucket = empty();
    } else {
      final SpeciesIndex speciesIndex = SpeciesIndex.of(
        contentBySpecies.keySet()
      );
      final double[] biomassesInKg = speciesIndex.newDoubleArray();
      for (final Entry<Species, Content> entry : contentBySpecies.entrySet()) {
        final Species species = checkNotNull(entry.getKey(), "species");
        final Content content = checkNotNull(entry.getValue(), "content");
        checkContentAmountInKg(species, content);
        biomassesInKg[speciesIndex.indexOf(species)] = content.asKg();
      }
      bucket = createFromOwnedArray(biomassesInKg, speciesIndex);
    }
    return bucket;
  }

  /**
   * @return a bucket over a fresh index of {@code biomassInKgBySpecies}'s
   *         species, or {@link Bucket#empty()} if none has positive weight
   */
  static Bucket ofBiomassMap(final Map<Species, Double> biomassInKgBySpecies) {
    checkNotNull(biomassInKgBySpecies, "biomassInKgBySpecies");
    final Bucket bucket;
    if (biomassInKgBySpecies.isEmpty()) {
      bucket = empty();
    } else {
      final SpeciesIndex speciesIndex = SpeciesIndex.of(
        biomassInKgBySpecies.keySet()
      );
      final double[] biomassesInKg = speciesIndex.newDoubleArray();
      for (final Entry<
        Species,
        Double
      > entry : biomassInKgBySpecies.entrySet()) {
        final Species species = checkNotNull(entry.getKey(), "species");
        final Double amountInKg = checkNotNull(entry.getValue(), "biomassInKg");
        checkAmountInKg(species, amountInKg);
        biomassesInKg[speciesIndex.indexOf(species)] = amountInKg;
      }
      bucket = createFromOwnedArray(biomassesInKg, speciesIndex);
    }
    return bucket;
  }

  /**
   * @param biomassesInKg the biomass of each species, in kilograms, indexed by
   *                      {@code speciesIndex}; copied
   * @param speciesIndex  the index giving each array position's species
   * @return a bucket over {@code speciesIndex} holding {@code biomassesInKg},
   *         or {@link Bucket#empty()} if no entry is positive
   * @throws IllegalArgumentException if the array's length doesn't match the
   *                                  index's size, or any entry is {@code NaN},
   *                                  infinite or negative
   */
  static Bucket create(
    final double[] biomassesInKg,
    final SpeciesIndex speciesIndex
  ) {
    checkNotNull(biomassesInKg, "biomassesInKg");
    checkNotNull(speciesIndex, "speciesIndex");
    checkArgument(
      biomassesInKg.length == speciesIndex.size(),
      "Biomass array length must match species index size"
    );
    return createFromOwnedArray(biomassesInKg.clone(), speciesIndex);
  }

  private static Bucket createFromOwnedArray(
    final double[] ownedBiomassesInKg,
    final SpeciesIndex speciesIndex
  ) {
    boolean hasFish = false;
    for (int i = 0; i < ownedBiomassesInKg.length; i++) {
      final double amountInKg = ownedBiomassesInKg[i];
      checkAmountInKg(speciesIndex.speciesAt(i), amountInKg);
      if (isPositive(amountInKg)) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(ownedBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  @SuppressWarnings("checkstyle:ReturnCount")
  public Optional<Content> getContent(final Species species) {
    final int i = speciesIndex.indexOf(species);
    if (i == -1) return Optional.empty();
    final double biomassInKg = biomassesInKg[i];
    if (!isPositive(biomassInKg)) return Optional.empty();
    return Optional.of(Biomass.ofKg(biomassInKg));
  }

  @Override
  public double getKg(final Species species) {
    final int i = speciesIndex.indexOf(species);
    return i == -1 ? 0.0 : biomassesInKg[i];
  }

  @Override
  Bucket addNonEmpty(final Bucket otherBucket) {
    final Bucket result;
    if (
      otherBucket instanceof final BiomassBucket otherBiomassBucket &&
      sameIndex(otherBiomassBucket)
    ) {
      result = addWithSameIndex(otherBiomassBucket);
    } else {
      result = super.addNonEmpty(otherBucket);
    }
    return result;
  }

  private Bucket addWithSameIndex(final BiomassBucket otherBiomassBucket) {
    final double[] summedBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double sumInKg =
        biomassesInKg[i] + otherBiomassBucket.biomassesInKg[i];
      if (!Double.isFinite(sumInKg) || sumInKg < 0) {
        throw cannotAddInvalidAmount(speciesIndex.speciesAt(i), sumInKg);
      }
      summedBiomassesInKg[i] = sumInKg;
      if (isPositive(sumInKg)) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(summedBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  Bucket subtractNonEmpty(final Bucket otherBucket) {
    final Bucket result;
    if (
      otherBucket instanceof final BiomassBucket otherBiomassBucket &&
      sameIndex(otherBiomassBucket)
    ) {
      result = subtractWithSameIndex(otherBiomassBucket);
    } else {
      result = super.subtractNonEmpty(otherBucket);
    }
    return result;
  }

  private Bucket subtractWithSameIndex(final BiomassBucket otherBiomassBucket) {
    final double[] remainingBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double heldBiomassInKg = biomassesInKg[i];
      final double takenBiomassInKg = otherBiomassBucket.biomassesInKg[i];
      if (takenBiomassInKg == 0.0) {
        remainingBiomassesInKg[i] = heldBiomassInKg;
      } else if (heldBiomassInKg == 0.0) {
        throw cannotSubtractAbsentSpecies(
          speciesIndex.speciesAt(i),
          Biomass.ofKg(takenBiomassInKg)
        );
      } else if (takenBiomassInKg > heldBiomassInKg) {
        throw cannotSubtractMoreThanHeld(
          speciesIndex.speciesAt(i),
          heldBiomassInKg,
          takenBiomassInKg
        );
      } else {
        final double remainingBiomassInKg = heldBiomassInKg - takenBiomassInKg;
        checkAmountInKg(speciesIndex.speciesAt(i), remainingBiomassInKg);
        remainingBiomassesInKg[i] = remainingBiomassInKg;
      }
      if (isPositive(remainingBiomassesInKg[i])) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(remainingBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  Bucket takePortionOfNonEmpty(final double proportion) {
    return multiplyNonEmpty(proportion);
  }

  @Override
  Bucket takePortionOfNonEmpty(final SpeciesIndexedDoubleArray proportions) {
    return sameIndex(proportions)
      ? takePortionWithSameIndex(proportions)
      : takePortionWithDifferentIndex(proportions);
  }

  private Bucket takePortionWithSameIndex(
    final SpeciesIndexedDoubleArray proportions
  ) {
    final double[] scaledBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double scaledBiomassInKg =
        biomassesInKg[i] * proportions.getDouble(i);
      checkAmountInKg(speciesIndex.speciesAt(i), scaledBiomassInKg);
      scaledBiomassesInKg[i] = scaledBiomassInKg;
      if (isPositive(scaledBiomassInKg)) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(scaledBiomassesInKg, speciesIndex)
      : empty();
  }

  private Bucket takePortionWithDifferentIndex(
    final SpeciesIndexedDoubleArray proportions
  ) {
    final SpeciesIndex proportionIndex = proportions.getSpeciesIndex();
    final double[] scaledBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double heldBiomassInKg = biomassesInKg[i];
      if (isPositive(heldBiomassInKg)) {
        final Species species = speciesIndex.speciesAt(i);
        final int indexInProportions = proportionIndex.indexOf(species);
        if (indexInProportions != -1) {
          final double scaledBiomassInKg =
            heldBiomassInKg * proportions.getDouble(indexInProportions);
          checkAmountInKg(species, scaledBiomassInKg);
          scaledBiomassesInKg[i] = scaledBiomassInKg;
          if (isPositive(scaledBiomassInKg)) {
            hasFish = true;
          }
        }
      }
    }
    return hasFish
      ? new BiomassBucket(scaledBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  Bucket multiplyNonEmpty(final double factor) {
    final double[] scaledBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double scaledBiomassInKg = biomassesInKg[i] * factor;
      checkAmountInKg(speciesIndex.speciesAt(i), scaledBiomassInKg);
      scaledBiomassesInKg[i] = scaledBiomassInKg;
      if (isPositive(scaledBiomassInKg)) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(scaledBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  Bucket averageWithNonEmpty(
    final Bucket otherBucket,
    final double otherBucketProportion
  ) {
    final Bucket result;
    if (
      otherBucket instanceof final BiomassBucket otherBiomassBucket &&
      sameIndex(otherBiomassBucket)
    ) {
      result = averageWithSameIndex(otherBiomassBucket, otherBucketProportion);
    } else {
      result = super.averageWithNonEmpty(otherBucket, otherBucketProportion);
    }
    return result;
  }

  private Bucket averageWithSameIndex(
    final BiomassBucket otherBiomassBucket,
    final double otherBucketProportion
  ) {
    final double thisProportion = 1.0 - otherBucketProportion;
    final double[] averagedBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double averagedBiomassInKg =
        biomassesInKg[i] * thisProportion +
        otherBiomassBucket.biomassesInKg[i] * otherBucketProportion;
      checkAmountInKg(speciesIndex.speciesAt(i), averagedBiomassInKg);
      averagedBiomassesInKg[i] = averagedBiomassInKg;
      if (isPositive(averagedBiomassInKg)) {
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(averagedBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  Bucket filterNonEmpty(final BiPredicate<Species, Content> predicate) {
    final double[] keptBiomassesInKg = new double[biomassesInKg.length];
    boolean hasFish = false;
    for (int i = 0; i < biomassesInKg.length; i++) {
      final double heldBiomassInKg = biomassesInKg[i];
      if (
        isPositive(heldBiomassInKg) &&
        predicate.test(speciesIndex.speciesAt(i), Biomass.ofKg(heldBiomassInKg))
      ) {
        keptBiomassesInKg[i] = heldBiomassInKg;
        hasFish = true;
      }
    }
    return hasFish
      ? new BiomassBucket(keptBiomassesInKg, speciesIndex)
      : empty();
  }

  @Override
  public void forEach(final BiConsumer<Species, Content> action) {
    for (int i = 0; i < biomassesInKg.length; i++) {
      if (isPositive(biomassesInKg[i])) {
        action.accept(
          speciesIndex.speciesAt(i),
          Biomass.ofKg(biomassesInKg[i])
        );
      }
    }
  }

  @Override
  public void forEachBiomassInKg(final ObjDoubleConsumer<Species> action) {
    for (int i = 0; i < biomassesInKg.length; i++) {
      if (isPositive(biomassesInKg[i])) {
        action.accept(speciesIndex.speciesAt(i), biomassesInKg[i]);
      }
    }
  }

  @Override
  public void forEachWithIndex(
    final SpeciesIndex otherSpeciesIndex,
    final DoubleIntConsumer action,
    final ObjDoubleConsumer<Species> missingSpeciesAction
  ) {
    if (this.speciesIndex == otherSpeciesIndex) {
      for (int i = 0; i < biomassesInKg.length; i++) {
        if (isPositive(biomassesInKg[i])) {
          action.accept(biomassesInKg[i], i);
        }
      }
    } else {
      super.forEachWithIndex(otherSpeciesIndex, action, missingSpeciesAction);
    }
  }

  @Override
  public double getTotalBiomassInKg() {
    double sumInKg = 0.0;
    for (final double biomassInKg : biomassesInKg) {
      if (isPositive(biomassInKg)) {
        sumInKg += biomassInKg;
      }
    }
    return sumInKg;
  }
}
