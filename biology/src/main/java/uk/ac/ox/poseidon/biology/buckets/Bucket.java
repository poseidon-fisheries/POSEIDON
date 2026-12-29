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

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.ObjDoubleConsumer;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;
import uk.ac.ox.poseidon.core.utils.DoubleIntConsumer;

/**
 * An immutable, per-species quantity of {@link Content} — the unit in which
 * fish are caught, carried, landed and sold throughout the model. Three forms
 * exist ({@link EmptyBucket}, {@code BiomassBucket}, {@code ContentBucket});
 * which one you get is an implementation detail chosen by {@link #newBuilder()}
 * based on the content, so always program against this class. The constructor
 * is package-private so that no class outside this package can add a form with
 * different rules.
 *
 * <p>
 * Every operation returns a new bucket rather than mutating this one, keeps
 * everything known about the fish (such as ages) or refuses, and lists a
 * species only if it has a positive weight. A bucket with no species is always
 * {@link #empty()}. Iterating over a bucket always visits species in sorted
 * order, however it is stored.
 *
 * <p>
 * Two buckets are {@code equals} exactly when their
 * {@link #getContentBySpecies()} maps are equal — which form produced them, any
 * underlying species-index width, and whether an absent species is stored as a
 * zero entry or not present at all are pure representation and don't affect
 * equality or {@code hashCode}. Content equality bottoms out in exact value
 * comparison (see {@link Biomass#equals}), so two buckets that are conceptually
 * "the same" may still compare unequal if they were built through different
 * arithmetic paths and accumulated floating-point error differently.
 */
public abstract class Bucket {

  Bucket() {}

  /** @return the shared empty bucket */
  public static Bucket empty() {
    return EmptyBucket.INSTANCE;
  }

  /**
   * @return a new builder, which picks the best-suited form at {@code build()}
   *         time
   */
  public static BucketBuilder newBuilder() {
    return new AdaptiveBucketBuilder();
  }

  /**
   * @param species     the species the biomass belongs to
   * @param biomassInKg the amount of biomass, in kilograms; must be finite and
   *                    non-negative
   * @return a bucket holding {@code biomassInKg} of {@code species}, or
   *         {@link #empty()} if that amount is zero
   * @throws IllegalArgumentException if {@code biomassInKg} is {@code NaN},
   *                                  infinite or negative
   */
  public static Bucket of(final Species species, final double biomassInKg) {
    checkNotNull(species, "species");
    checkAmountInKg(species, biomassInKg);
    return biomassInKg == 0.0
      ? empty()
      : BiomassBucket.create(
          new double[] { biomassInKg },
          SpeciesIndex.of(species)
        );
  }

  /**
   * @param species the species the content belongs to
   * @param content the content
   * @return a bucket holding {@code content} for {@code species}, or
   *         {@link #empty()} if the content has zero weight
   * @throws IllegalArgumentException if {@code content}'s weight is {@code NaN},
   *                                  infinite or negative
   */
  public static Bucket of(final Species species, final Content content) {
    checkNotNull(species, "species");
    checkNotNull(content, "content");
    return of(ImmutableMap.of(species, content));
  }

  /**
   * @param map the content to hold, per species
   * @return a bucket holding {@code map}'s entries with positive weight, or
   *         {@link #empty()} if there are none
   * @throws IllegalArgumentException if any entry's weight is {@code NaN},
   *                                  infinite or negative
   */
  public static Bucket of(final Map<Species, Content> map) {
    return newBuilder().add(map).build();
  }

  /**
   * @param biomassesInKg the biomass of each species, in kilograms, indexed by
   *                      {@code speciesIndex}
   * @param speciesIndex  the index giving each array position's species
   * @return a bucket holding the given biomasses, or {@link #empty()} if
   *         they're all zero
   * @throws IllegalArgumentException if the array's length doesn't match the
   *                                  index's size, or any entry is {@code NaN},
   *                                  infinite or negative
   */
  public static Bucket of(
    final double[] biomassesInKg,
    final SpeciesIndex speciesIndex
  ) {
    return BiomassBucket.create(biomassesInKg, speciesIndex);
  }

  static void checkAmountInKg(final Species species, final double amountInKg) {
    if (!Double.isFinite(amountInKg) || amountInKg < 0) {
      throw new IllegalArgumentException(
        "Amount for species %s must be finite and non-negative but was %s".formatted(
          species,
          amountInKg
        )
      );
    }
  }

  static void checkContentAmountInKg(
    final Species species,
    final Content content
  ) {
    final double amountInKg;
    try {
      amountInKg = content.asKg();
    } catch (final IllegalArgumentException e) {
      throw new IllegalArgumentException(
        "Invalid amount for species %s: %s".formatted(species, e.getMessage()),
        e
      );
    }
    checkAmountInKg(species, amountInKg);
  }

  static void checkProportion(final double proportion) {
    if (!(proportion >= 0 && proportion <= 1)) {
      throw new IllegalArgumentException(
        "Proportion must be between 0 and 1 but was %s".formatted(proportion)
      );
    }
  }

  static void checkProportion(final Species species, final double proportion) {
    if (!(proportion >= 0 && proportion <= 1)) {
      throw new IllegalArgumentException(
        "Proportion for species %s must be between 0 and 1 but was %s".formatted(
          species,
          proportion
        )
      );
    }
  }

  static void checkAllProportions(final SpeciesIndexedDoubleArray proportions) {
    final SpeciesIndex speciesIndex = proportions.getSpeciesIndex();
    final int size = speciesIndex.size();
    for (int i = 0; i < size; i++) {
      checkProportion(speciesIndex.speciesAt(i), proportions.getDouble(i));
    }
  }

  static IllegalArgumentException cannotAddInvalidAmount(
    final Species species,
    final double sumInKg
  ) {
    return new IllegalArgumentException(
      "Cannot add for species %s: sum must be finite and non-negative but was %s".formatted(
        species,
        sumInKg
      )
    );
  }

  static IllegalArgumentException cannotSubtractAbsentSpecies(
    final Species species,
    final Content contentToSubtract
  ) {
    final String amountDescription =
      contentToSubtract instanceof Biomass
        ? contentToSubtract.asKg() + " kg"
        : contentToSubtract.toString();
    return new IllegalArgumentException(
      "Cannot subtract %s of species %s from 0 kg held".formatted(
        amountDescription,
        species
      )
    );
  }

  static IllegalArgumentException cannotSubtractMoreThanHeld(
    final Species species,
    final double heldBiomassInKg,
    final double takenBiomassInKg
  ) {
    return new IllegalArgumentException(
      "Cannot subtract %s kg of species %s from %s kg held".formatted(
        takenBiomassInKg,
        species,
        heldBiomassInKg
      )
    );
  }

  private static Content subtractContent(
    final Species species,
    final Content existingContent,
    final Content contentToSubtract
  ) {
    try {
      final Content remainingContent = existingContent.subtract(
        contentToSubtract
      );
      checkAmountInKg(species, remainingContent.asKg());
      return remainingContent;
    } catch (final IllegalArgumentException e) {
      if (
        existingContent instanceof final Biomass heldBiomass &&
        contentToSubtract instanceof final Biomass takenBiomass &&
        takenBiomass.asKg() > heldBiomass.asKg()
      ) {
        throw cannotSubtractMoreThanHeld(
          species,
          heldBiomass.asKg(),
          takenBiomass.asKg()
        );
      }
      throw new IllegalArgumentException(
        "Cannot subtract for species %s: %s".formatted(species, e.getMessage()),
        e
      );
    }
  }

  private static Content takePortionOfContent(
    final Species species,
    final Content content,
    final double proportion
  ) {
    try {
      final Content portion = content.takePortion(proportion);
      checkAmountInKg(species, portion.asKg());
      return portion;
    } catch (final IllegalArgumentException e) {
      throw new IllegalArgumentException(
        "Cannot take portion for species %s: %s".formatted(
          species,
          e.getMessage()
        ),
        e
      );
    }
  }

  private static Content multiplyContent(
    final Species species,
    final Content content,
    final double factor
  ) {
    try {
      final Content scaledContent = content.multiply(factor);
      checkAmountInKg(species, scaledContent.asKg());
      return scaledContent;
    } catch (final IllegalArgumentException e) {
      throw new IllegalArgumentException(
        "Cannot scale content for species %s: %s".formatted(
          species,
          e.getMessage()
        ),
        e
      );
    }
  }

  @Override
  public final boolean equals(final Object other) {
    return (
      this == other ||
      (other instanceof final Bucket otherBucket &&
        getContentBySpecies().equals(otherBucket.getContentBySpecies()))
    );
  }

  @Override
  public final int hashCode() {
    return getContentBySpecies().hashCode();
  }

  /**
   * @param otherBucket the bucket to add to this one
   * @return a bucket holding this bucket's content plus {@code otherBucket}'s,
   *         species by species; returns the other bucket unchanged when one of
   *         the two is empty
   * @throws IllegalArgumentException if both buckets hold a species with
   *                                  different kinds of content, or a sum
   *                                  overflows
   */
  public final Bucket add(final Bucket otherBucket) {
    checkNotNull(otherBucket, "otherBucket");
    final Bucket sum;
    if (isEmpty()) {
      sum = otherBucket;
    } else if (otherBucket.isEmpty()) {
      sum = this;
    } else {
      sum = addNonEmpty(otherBucket);
    }
    return sum;
  }

  Bucket addNonEmpty(final Bucket otherBucket) {
    return newBuilder().add(this).add(otherBucket).build();
  }

  /**
   * @param otherBucket the content to remove, species by species
   * @return a bucket holding this bucket's content minus {@code otherBucket}'s
   * @throws IllegalArgumentException if {@code otherBucket} holds a species
   *                                  this bucket does not hold, holds more of a
   *                                  species than this bucket does, or holds a
   *                                  different kind of content for a species
   */
  public final Bucket subtract(final Bucket otherBucket) {
    checkNotNull(otherBucket, "otherBucket");
    final Bucket remainder;
    if (otherBucket.isEmpty()) {
      remainder = this;
    } else if (isEmpty()) {
      final Map.Entry<Species, Content> firstEntry = otherBucket
        .getContentBySpecies()
        .entrySet()
        .iterator()
        .next();
      throw cannotSubtractAbsentSpecies(
        firstEntry.getKey(),
        firstEntry.getValue()
      );
    } else {
      remainder = subtractNonEmpty(otherBucket);
    }
    return remainder;
  }

  Bucket subtractNonEmpty(final Bucket otherBucket) {
    final Map<Species, Content> thisContentBySpecies = getContentBySpecies();
    final Map<Species, Content> otherContentBySpecies =
      otherBucket.getContentBySpecies();
    final NavigableSet<Species> allSpecies = new TreeSet<>(
      thisContentBySpecies.keySet()
    );
    allSpecies.addAll(otherContentBySpecies.keySet());
    final BucketBuilder remainderBuilder = newBuilder();
    for (final Species species : allSpecies) {
      final Content existingContent = thisContentBySpecies.get(species);
      final Content contentToSubtract = otherContentBySpecies.get(species);
      if (contentToSubtract == null) {
        remainderBuilder.add(species, existingContent);
      } else if (existingContent == null) {
        throw cannotSubtractAbsentSpecies(species, contentToSubtract);
      } else {
        remainderBuilder.add(
          species,
          subtractContent(species, existingContent, contentToSubtract)
        );
      }
    }
    return remainderBuilder.build();
  }

  /**
   * Returns a fraction of every species in this bucket, keeping the same kind
   * of content for each species.
   *
   * @param proportion the fraction to take, in {@code [0, 1]}
   * @return a bucket holding {@code proportion} of each species' content
   * @throws IllegalArgumentException if {@code proportion} is outside
   *                                  {@code [0, 1]}, including {@code NaN}
   */
  public final Bucket takePortion(final double proportion) {
    checkProportion(proportion);
    return isEmpty() ? this : takePortionOfNonEmpty(proportion);
  }

  Bucket takePortionOfNonEmpty(final double proportion) {
    final BucketBuilder portionBuilder = newBuilder();
    forEach((species, content) ->
      portionBuilder.add(
        species,
        takePortionOfContent(species, content, proportion)
      )
    );
    return portionBuilder.build();
  }

  /**
   * Returns a per-species fraction of this bucket, keeping the same kind of
   * content for each species. A species without a proportion in
   * {@code proportions} isn't taken. Every proportion in {@code proportions} is
   * checked first, including those of species this bucket doesn't hold and even
   * when this bucket is empty.
   *
   * @param proportions the fraction to take per species, each in {@code [0, 1]}
   * @return a bucket holding the taken portion of each species present in
   *         {@code proportions}
   * @throws IllegalArgumentException if any proportion in {@code proportions}
   *                                  is outside {@code [0, 1]}, including
   *                                  {@code NaN}
   */
  public final Bucket takePortion(final SpeciesIndexedDoubleArray proportions) {
    checkNotNull(proportions, "proportions");
    checkAllProportions(proportions);
    return isEmpty() ? this : takePortionOfNonEmpty(proportions);
  }

  Bucket takePortionOfNonEmpty(final SpeciesIndexedDoubleArray proportions) {
    final SpeciesIndex proportionIndex = proportions.getSpeciesIndex();
    final BucketBuilder portionBuilder = newBuilder();
    forEach((species, content) -> {
      final int i = proportionIndex.indexOf(species);
      if (i != -1) {
        portionBuilder.add(
          species,
          takePortionOfContent(species, content, proportions.getDouble(i))
        );
      }
    });
    return portionBuilder.build();
  }

  /**
   * Averages this bucket with {@code otherBucket}, returning
   * {@code (1 - otherBucketProportion)} of this bucket plus
   * {@code otherBucketProportion} of {@code otherBucket}, with a species
   * missing from either counting as zero there. A proportion of {@code 0} or
   * {@code 1} is not a shortcut to returning either bucket unchanged, because
   * each content is multiplied so that averaging whole fish yields fractional
   * numbers.
   *
   * @param otherBucket           the other bucket in the average
   * @param otherBucketProportion the proportion applying to
   *                              {@code otherBucket}, in {@code [0, 1]}; with
   *                              {@code 0.25}, the result is 25%
   *                              {@code otherBucket} and 75% this bucket
   * @return the averaged bucket
   * @throws IllegalArgumentException if {@code otherBucketProportion} is
   *                                  outside {@code [0, 1]}, including
   *                                  {@code NaN}, or both buckets hold a
   *                                  species with different kinds of content
   */
  public final Bucket averageWith(
    final Bucket otherBucket,
    final double otherBucketProportion
  ) {
    checkNotNull(otherBucket, "otherBucket");
    checkProportion(otherBucketProportion);
    final Bucket average;
    if (isEmpty() && otherBucket.isEmpty()) {
      average = this;
    } else if (isEmpty()) {
      average = otherBucket.multiplyNonEmpty(otherBucketProportion);
    } else if (otherBucket.isEmpty()) {
      average = multiplyNonEmpty(1.0 - otherBucketProportion);
    } else {
      average = averageWithNonEmpty(otherBucket, otherBucketProportion);
    }
    return average;
  }

  Bucket multiplyNonEmpty(final double factor) {
    final BucketBuilder bucketBuilder = newBuilder();
    forEach((species, content) ->
      bucketBuilder.add(species, multiplyContent(species, content, factor))
    );
    return bucketBuilder.build();
  }

  Bucket averageWithNonEmpty(
    final Bucket otherBucket,
    final double otherBucketProportion
  ) {
    final double thisProportion = 1.0 - otherBucketProportion;
    final Map<Species, Content> thisContentBySpecies = getContentBySpecies();
    final Map<Species, Content> otherContentBySpecies =
      otherBucket.getContentBySpecies();
    final NavigableSet<Species> allSpecies = new TreeSet<>(
      thisContentBySpecies.keySet()
    );
    allSpecies.addAll(otherContentBySpecies.keySet());
    final BucketBuilder averageBuilder = newBuilder();
    for (final Species species : allSpecies) {
      final Content thisContent = thisContentBySpecies.get(species);
      final Content otherContent = otherContentBySpecies.get(species);
      if (thisContent != null) {
        averageBuilder.add(
          species,
          multiplyContent(species, thisContent, thisProportion)
        );
      }
      if (otherContent != null) {
        averageBuilder.add(
          species,
          multiplyContent(species, otherContent, otherBucketProportion)
        );
      }
    }
    return averageBuilder.build();
  }

  /**
   * @param predicate tested against each species and its content
   * @return a bucket holding only the species matching {@code predicate}, their
   *         content untouched
   */
  public final Bucket filter(final BiPredicate<Species, Content> predicate) {
    checkNotNull(predicate, "predicate");
    return isEmpty() ? this : filterNonEmpty(predicate);
  }

  Bucket filterNonEmpty(final BiPredicate<Species, Content> predicate) {
    final BucketBuilder bucketBuilder = newBuilder();
    forEach((species, content) -> {
      if (predicate.test(species, content)) {
        bucketBuilder.add(species, content);
      }
    });
    return bucketBuilder.build();
  }

  /**
   * @param mapper applied to each species' content to produce its new content
   * @return a bucket holding the mapped content, dropping species whose mapped
   *         content has zero weight
   * @throws IllegalArgumentException if {@code mapper} returns content with
   *                                  {@code NaN}, infinite or negative weight
   */
  public final Bucket mapContent(
    final BiFunction<Species, Content, Content> mapper
  ) {
    checkNotNull(mapper, "mapper");
    return isEmpty() ? this : mapNonEmptyContent(mapper);
  }

  Bucket mapNonEmptyContent(
    final BiFunction<Species, Content, Content> mapper
  ) {
    final BucketBuilder bucketBuilder = newBuilder();
    forEach((species, content) ->
      bucketBuilder.add(species, mapper.apply(species, content))
    );
    return bucketBuilder.build();
  }

  /** @return whether this bucket holds no content at all */
  public final boolean isEmpty() {
    return this == EmptyBucket.INSTANCE;
  }

  /** @return the total biomass across every species */
  public final Biomass getTotalBiomass() {
    return Biomass.ofKg(getTotalBiomassInKg());
  }

  /** @return the total biomass across every species, in kilograms */
  public double getTotalBiomassInKg() {
    final double[] totalInKg = { 0.0 };
    forEachBiomassInKg((_, biomassInKg) -> totalInKg[0] += biomassInKg);
    return totalInKg[0];
  }

  /**
   * @return this bucket's content, per species, in sorted species order; never
   *         holds an entry without positive weight
   */
  public abstract Map<Species, Content> getContentBySpecies();

  /**
   * @return the species this bucket holds content for, in sorted order
   */
  public final Set<Species> getSpecies() {
    return getContentBySpecies().keySet();
  }

  /**
   * @return {@code species}' content, or empty if this bucket holds none of it
   */
  public Optional<? extends Content> getContent(final Species species) {
    return Optional.ofNullable(getContentBySpecies().get(species));
  }

  /**
   * @return {@code species}' biomass in kilograms, or {@code 0} if this bucket
   *         holds none of it
   */
  public double getKg(final Species species) {
    return getContent(species).map(Content::asKg).orElse(0.0);
  }

  /**
   * @param action called once per species holding content, in sorted species
   *               order
   */
  public void forEach(final BiConsumer<Species, Content> action) {
    getContentBySpecies().forEach(action);
  }

  /**
   * @param action called once per species holding content, in sorted species
   *               order, with its biomass in kilograms
   */
  public void forEachBiomassInKg(final ObjDoubleConsumer<Species> action) {
    forEach((species, content) -> action.accept(species, content.asKg()));
  }

  /**
   * Like
   * {@link #forEachWithIndex(SpeciesIndex, DoubleIntConsumer, ObjDoubleConsumer)},
   * but silently skipping species absent from {@code speciesIndex}.
   *
   * @param speciesIndex the index whose positions are passed to {@code action}
   * @param action       called with each species' biomass in kilograms and its
   *                     position in {@code speciesIndex}
   */
  public final void forEachWithIndex(
    final SpeciesIndex speciesIndex,
    final DoubleIntConsumer action
  ) {
    forEachWithIndex(speciesIndex, action, (_, _) -> {});
  }

  /**
   * @param speciesIndex         the index whose positions are passed to
   *                             {@code action}
   * @param action               called with each species' biomass in kilograms
   *                             and its position in {@code speciesIndex}
   * @param missingSpeciesAction called instead, with the species and its
   *                             biomass in kilograms, for species absent from
   *                             {@code speciesIndex}
   */
  public void forEachWithIndex(
    final SpeciesIndex speciesIndex,
    final DoubleIntConsumer action,
    final ObjDoubleConsumer<Species> missingSpeciesAction
  ) {
    forEachBiomassInKg((species, biomassInKg) -> {
      final int i = speciesIndex.indexOf(species);
      if (i == -1) {
        missingSpeciesAction.accept(species, biomassInKg);
      } else {
        action.accept(biomassInKg, i);
      }
    });
  }
}
