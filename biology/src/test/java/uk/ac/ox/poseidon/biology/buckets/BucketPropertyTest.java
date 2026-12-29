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

import static dev.hegel.Generators.doubles;
import static dev.hegel.Generators.just;
import static dev.hegel.Generators.oneOf;
import static dev.hegel.Generators.sampledFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.data.Offset.offset;

import dev.hegel.HegelTest;
import dev.hegel.TestCase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;

final class BucketPropertyTest {

  private static final Species A = new Species("A", null, "A");
  private static final Species B_ADULT = new Species("B", "adult", "B");
  private static final Species B_JUVENILE = new Species("B", "juvenile", "B");
  private static final Species C = new Species("C", null, "C");
  private static final List<Species> SPECIES = List.of(
    A,
    B_ADULT,
    B_JUVENILE,
    C
  );
  private static final List<BucketRepresentation> ALL_REPRESENTATIONS = List.of(
    BucketRepresentation.values()
  );
  private static final List<BucketRepresentation> NON_EMPTY_REPRESENTATIONS =
    List.of(
      BucketRepresentation.BIOMASS_OWN_INDEX,
      BucketRepresentation.BIOMASS_SHARED_INDEX,
      BucketRepresentation.CONTENT
    );
  private static final SpeciesIndex SHARED_SPECIES_INDEX = SpeciesIndex.of(
    SPECIES
  );
  private static final double MAX_BIOMASS_IN_KG = 1000.0;
  private static final double RELATIVE_TOLERANCE = 1e-9;

  private enum BucketRepresentation {
    EMPTY,
    BIOMASS_OWN_INDEX,
    BIOMASS_SHARED_INDEX,
    CONTENT
  }

  private static Bucket buildBucket(
    final Map<Species, Double> positiveBiomassesInKg,
    final BucketRepresentation representation
  ) {
    return switch (representation) {
      case EMPTY -> EmptyBucket.INSTANCE;
      case BIOMASS_OWN_INDEX -> BiomassBucket.ofBiomassMap(
        positiveBiomassesInKg
      );
      case BIOMASS_SHARED_INDEX -> {
        final double[] biomassesInKg = SHARED_SPECIES_INDEX.newDoubleArray();
        positiveBiomassesInKg.forEach(
          (species, biomassInKg) ->
            biomassesInKg[SHARED_SPECIES_INDEX.indexOf(species)] = biomassInKg
        );
        yield BiomassBucket.create(biomassesInKg, SHARED_SPECIES_INDEX);
      }
      case CONTENT -> ContentBucket.ofBiomassMap(positiveBiomassesInKg);
    };
  }

  private static Map<Species, Double> drawPositiveBiomassesInKg(
    final TestCase testCase,
    final String labelPrefix
  ) {
    final Map<Species, Double> positiveBiomassesInKg = new LinkedHashMap<>();
    for (final Species species : SPECIES) {
      final double biomassInKg = testCase.draw(
        oneOf(just(0.0), doubles().min(0.0).max(MAX_BIOMASS_IN_KG)),
        labelPrefix + "." + species
      );
      if (biomassInKg > 0.0) {
        positiveBiomassesInKg.put(species, biomassInKg);
      }
    }
    return positiveBiomassesInKg;
  }

  private static Bucket drawBucket(
    final TestCase testCase,
    final String representationLabel,
    final String biomassLabelPrefix
  ) {
    final BucketRepresentation representation = testCase.draw(
      sampledFrom(ALL_REPRESENTATIONS),
      representationLabel
    );
    final Map<Species, Double> positiveBiomassesInKg =
      representation == BucketRepresentation.EMPTY
        ? Map.of()
        : drawPositiveBiomassesInKg(testCase, biomassLabelPrefix);
    return buildBucket(positiveBiomassesInKg, representation);
  }

  private static void drawOtherSpeciesBiomasses(
    final TestCase testCase,
    final Species targetSpecies,
    final BucketRepresentation originalRepresentation,
    final BucketRepresentation removalRepresentation,
    final Map<Species, Double> originalBiomassesInKg,
    final Map<Species, Double> removalBiomassesInKg
  ) {
    if (originalRepresentation != BucketRepresentation.EMPTY) {
      for (final Species species : SPECIES) {
        if (!species.equals(targetSpecies)) {
          final double originalBiomassInKg = testCase.draw(
            oneOf(just(0.0), doubles().min(0.0).max(MAX_BIOMASS_IN_KG)),
            "original." + species
          );
          if (originalBiomassInKg > 0.0) {
            originalBiomassesInKg.put(species, originalBiomassInKg);
            final double removalBiomassInKg = testCase.draw(
              oneOf(just(0.0), doubles().min(0.0).max(originalBiomassInKg)),
              "removal." + species
            );
            if (removalBiomassInKg > 0.0) {
              removalBiomassesInKg.put(species, removalBiomassInKg);
            }
          }
        }
      }
    }
  }

  private static void checkNoEmptyEntriesAndEmptyIdentity(final Bucket bucket) {
    if (bucket.isEmpty()) {
      assertThat(bucket).isSameAs(Bucket.empty());
    } else {
      assertThat(bucket.getContentBySpecies()).isNotEmpty();
      bucket
        .getContentBySpecies()
        .forEach((species, content) ->
          assertThat(content.asKg())
            .as("weight of listed species %s", species)
            .isPositive()
        );
    }
  }

  private static void checkReadingsMatch(
    final Bucket biomassBucket,
    final Bucket contentBucket
  ) {
    checkNoEmptyEntriesAndEmptyIdentity(biomassBucket);
    checkNoEmptyEntriesAndEmptyIdentity(contentBucket);
    assertThat(biomassBucket).isEqualTo(contentBucket);
    assertThat(biomassBucket.hashCode()).isEqualTo(contentBucket.hashCode());
    assertThat(biomassBucket.isEmpty()).isEqualTo(contentBucket.isEmpty());
    assertThat(biomassBucket.getTotalBiomassInKg()).isEqualTo(
      contentBucket.getTotalBiomassInKg()
    );
    assertThat(biomassBucket.getTotalBiomass()).isEqualTo(
      contentBucket.getTotalBiomass()
    );
    assertThat(biomassBucket.getSpecies()).containsExactlyElementsOf(
      contentBucket.getSpecies()
    );
    assertThat(
      biomassBucket.getContentBySpecies().entrySet()
    ).containsExactlyElementsOf(contentBucket.getContentBySpecies().entrySet());
    for (final Species species : SPECIES) {
      assertThat(biomassBucket.getContent(species)).isEqualTo(
        contentBucket.getContent(species)
      );
      assertThat(biomassBucket.getKg(species)).isEqualTo(
        contentBucket.getKg(species)
      );
    }

    final List<Species> fastOrder = new ArrayList<>();
    final List<Species> generalOrder = new ArrayList<>();
    biomassBucket.forEach((species, _) -> fastOrder.add(species));
    contentBucket.forEach((species, _) -> generalOrder.add(species));
    assertThat(fastOrder).containsExactlyElementsOf(generalOrder);

    final List<Species> fastKgOrder = new ArrayList<>();
    final List<Species> generalKgOrder = new ArrayList<>();
    biomassBucket.forEachBiomassInKg((species, _) -> fastKgOrder.add(species));
    contentBucket.forEachBiomassInKg((species, _) ->
      generalKgOrder.add(species)
    );
    assertThat(fastKgOrder).containsExactlyElementsOf(generalKgOrder);

    final List<String> fastIndexed = new ArrayList<>();
    final List<String> generalIndexed = new ArrayList<>();
    biomassBucket.forEachWithIndex(
      SHARED_SPECIES_INDEX,
      (kg, i) -> fastIndexed.add(i + ":" + kg),
      (s, kg) -> fastIndexed.add("missing:" + s + ":" + kg)
    );
    contentBucket.forEachWithIndex(
      SHARED_SPECIES_INDEX,
      (kg, i) -> generalIndexed.add(i + ":" + kg),
      (s, kg) -> generalIndexed.add("missing:" + s + ":" + kg)
    );
    assertThat(fastIndexed).containsExactlyElementsOf(generalIndexed);
  }

  private static void checkSameResultOrSameRefusal(
    final Supplier<Bucket> fastOperation,
    final Supplier<Bucket> generalOperation
  ) {
    Bucket fastResult = null;
    IllegalArgumentException fastException = null;
    try {
      fastResult = fastOperation.get();
    } catch (final IllegalArgumentException e) {
      fastException = e;
    }

    Bucket generalResult = null;
    IllegalArgumentException generalException = null;
    try {
      generalResult = generalOperation.get();
    } catch (final IllegalArgumentException e) {
      generalException = e;
    }

    if (fastException != null || generalException != null) {
      assertThat(fastException).isNotNull();
      assertThat(generalException).isNotNull();
      assertThat(fastException.getMessage()).isEqualTo(
        generalException.getMessage()
      );
    } else {
      checkNoEmptyEntriesAndEmptyIdentity(fastResult);
      checkNoEmptyEntriesAndEmptyIdentity(generalResult);
      assertThat(fastResult).isEqualTo(generalResult);
    }
  }

  @HegelTest
  void fastAndGeneralFormsAgreeOnAllOperationsAndReadings(
    final TestCase testCase
  ) {
    final Map<Species, Double> firstBiomasses = drawPositiveBiomassesInKg(
      testCase,
      "first"
    );
    final Map<Species, Double> secondBiomasses = drawPositiveBiomassesInKg(
      testCase,
      "second"
    );
    final Bucket fastFirst = buildBucket(
      firstBiomasses,
      BucketRepresentation.BIOMASS_SHARED_INDEX
    );
    final Bucket generalFirst = buildBucket(
      firstBiomasses,
      BucketRepresentation.CONTENT
    );
    final Bucket fastSecond = buildBucket(
      secondBiomasses,
      BucketRepresentation.BIOMASS_SHARED_INDEX
    );
    final Bucket generalSecond = buildBucket(
      secondBiomasses,
      BucketRepresentation.CONTENT
    );

    checkReadingsMatch(fastFirst, generalFirst);
    checkReadingsMatch(fastSecond, generalSecond);

    checkSameResultOrSameRefusal(
      () -> fastFirst.add(fastSecond),
      () -> generalFirst.add(generalSecond)
    );
    checkSameResultOrSameRefusal(
      () -> fastFirst.subtract(fastSecond),
      () -> generalFirst.subtract(generalSecond)
    );

    final double proportion = testCase.draw(
      oneOf(just(0.0), just(1.0), doubles().min(0.0).max(1.0)),
      "proportion"
    );
    checkSameResultOrSameRefusal(
      () -> fastFirst.takePortion(proportion),
      () -> generalFirst.takePortion(proportion)
    );
    checkSameResultOrSameRefusal(
      () -> fastFirst.averageWith(fastSecond, proportion),
      () -> generalFirst.averageWith(generalSecond, proportion)
    );

    final double[] proportionValues = new double[SPECIES.size()];
    for (int i = 0; i < SPECIES.size(); i++) {
      proportionValues[i] = testCase.draw(
        oneOf(just(0.0), just(1.0), doubles().min(0.0).max(1.0)),
        "proportions." + SPECIES.get(i)
      );
    }
    final SpeciesIndexedDoubleArray sharedProportions =
      SpeciesIndexedDoubleArray.of(proportionValues, SHARED_SPECIES_INDEX);
    checkSameResultOrSameRefusal(
      () -> fastFirst.takePortion(sharedProportions),
      () -> generalFirst.takePortion(sharedProportions)
    );

    final SpeciesIndexedDoubleArray subsetProportions =
      SpeciesIndexedDoubleArray.of(
        new double[] { proportionValues[0], proportionValues[2] },
        SpeciesIndex.of(A, B_JUVENILE)
      );
    checkSameResultOrSameRefusal(
      () -> fastFirst.takePortion(subsetProportions),
      () -> generalFirst.takePortion(subsetProportions)
    );

    final double thresholdInKg = testCase.draw(
      doubles().min(0.0).max(MAX_BIOMASS_IN_KG),
      "thresholdInKg"
    );
    checkSameResultOrSameRefusal(
      () -> fastFirst.filter((_, content) -> content.asKg() >= thresholdInKg),
      () -> generalFirst.filter((_, content) -> content.asKg() >= thresholdInKg)
    );
  }

  @HegelTest
  void addingThenSubtractingLeavesOriginalContentsForEveryRepresentation(
    final TestCase testCase
  ) {
    final Bucket originalBucket = drawBucket(
      testCase,
      "originalRepresentation",
      "original"
    );
    final Bucket addedBucket = drawBucket(
      testCase,
      "addedRepresentation",
      "added"
    );

    final Bucket restoredBucket = originalBucket
      .add(addedBucket)
      .subtract(addedBucket);

    checkNoEmptyEntriesAndEmptyIdentity(restoredBucket);
    for (final Species species : SPECIES) {
      final double originalBiomassInKg = originalBucket.getKg(species);
      final double addedBiomassInKg = addedBucket.getKg(species);
      final double toleranceInKg =
        RELATIVE_TOLERANCE * Math.max(originalBiomassInKg, addedBiomassInKg);
      assertThat(restoredBucket.getKg(species))
        .as("kg of %s after add and subtract", species)
        .isCloseTo(originalBiomassInKg, offset(toleranceInKg));
    }
  }

  @HegelTest
  void subtractingAbsentSpeciesIsRefusedForEveryRepresentation(
    final TestCase testCase
  ) {
    final Species absentSpecies = testCase.draw(
      sampledFrom(SPECIES),
      "absentSpecies"
    );
    final BucketRepresentation originalRepresentation = testCase.draw(
      sampledFrom(ALL_REPRESENTATIONS),
      "originalRepresentation"
    );
    final BucketRepresentation removalRepresentation = testCase.draw(
      sampledFrom(NON_EMPTY_REPRESENTATIONS),
      "removalRepresentation"
    );
    final Map<Species, Double> originalBiomassesInKg = new LinkedHashMap<>();
    final Map<Species, Double> removalBiomassesInKg = new LinkedHashMap<>();
    final double absentSpeciesRemovalBiomassInKg = testCase.draw(
      doubles().min(Double.MIN_VALUE).max(MAX_BIOMASS_IN_KG),
      "removal." + absentSpecies
    );
    removalBiomassesInKg.put(absentSpecies, absentSpeciesRemovalBiomassInKg);
    drawOtherSpeciesBiomasses(
      testCase,
      absentSpecies,
      originalRepresentation,
      removalRepresentation,
      originalBiomassesInKg,
      removalBiomassesInKg
    );
    final Bucket originalBucket = buildBucket(
      originalBiomassesInKg,
      originalRepresentation
    );
    final Bucket removalBucket = buildBucket(
      removalBiomassesInKg,
      removalRepresentation
    );

    assertThatIllegalArgumentException().isThrownBy(() ->
      originalBucket.subtract(removalBucket)
    );
  }

  @HegelTest
  void subtractingMoreThanHeldIsRefusedForEveryRepresentation(
    final TestCase testCase
  ) {
    final Species exceededSpecies = testCase.draw(
      sampledFrom(SPECIES),
      "exceededSpecies"
    );
    final BucketRepresentation originalRepresentation = testCase.draw(
      sampledFrom(NON_EMPTY_REPRESENTATIONS),
      "originalRepresentation"
    );
    final BucketRepresentation removalRepresentation = testCase.draw(
      sampledFrom(NON_EMPTY_REPRESENTATIONS),
      "removalRepresentation"
    );
    final Map<Species, Double> originalBiomassesInKg = new LinkedHashMap<>();
    final Map<Species, Double> removalBiomassesInKg = new LinkedHashMap<>();
    final double originalBiomassInKg = testCase.draw(
      doubles().min(Double.MIN_VALUE).max(MAX_BIOMASS_IN_KG),
      "original." + exceededSpecies
    );
    final double removalBiomassInKg = testCase.draw(
      doubles()
        .min(Math.nextUp(originalBiomassInKg))
        .max(originalBiomassInKg + MAX_BIOMASS_IN_KG),
      "removal." + exceededSpecies
    );
    originalBiomassesInKg.put(exceededSpecies, originalBiomassInKg);
    removalBiomassesInKg.put(exceededSpecies, removalBiomassInKg);
    drawOtherSpeciesBiomasses(
      testCase,
      exceededSpecies,
      originalRepresentation,
      removalRepresentation,
      originalBiomassesInKg,
      removalBiomassesInKg
    );
    final Bucket originalBucket = buildBucket(
      originalBiomassesInKg,
      originalRepresentation
    );
    final Bucket removalBucket = buildBucket(
      removalBiomassesInKg,
      removalRepresentation
    );

    assertThatIllegalArgumentException().isThrownBy(() ->
      originalBucket.subtract(removalBucket)
    );
  }
}
