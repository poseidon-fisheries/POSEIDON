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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;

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
      BucketRepresentation.SINGLE_SPECIES,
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
    SINGLE_SPECIES,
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
      case SINGLE_SPECIES -> {
        final Map.Entry<Species, Double> entry = positiveBiomassesInKg
          .entrySet()
          .iterator()
          .next();
        yield new SingleSpeciesBiomassBucket(entry.getKey(), entry.getValue());
      }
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
    final List<Species> candidateSpecies,
    final String labelPrefix
  ) {
    final Map<Species, Double> positiveBiomassesInKg = new LinkedHashMap<>();
    for (final Species species : candidateSpecies) {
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
    final Map<Species, Double> positiveBiomassesInKg = switch (representation) {
      case EMPTY -> Map.of();
      case SINGLE_SPECIES -> {
        final Species species = testCase.draw(
          sampledFrom(SPECIES),
          biomassLabelPrefix + ".species"
        );
        final double biomassInKg = testCase.draw(
          doubles().min(Double.MIN_VALUE).max(MAX_BIOMASS_IN_KG),
          biomassLabelPrefix + "." + species
        );
        yield Map.of(species, biomassInKg);
      }
      case
        BIOMASS_OWN_INDEX,
        BIOMASS_SHARED_INDEX,
        CONTENT -> drawPositiveBiomassesInKg(
        testCase,
        SPECIES,
        biomassLabelPrefix
      );
    };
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
    final boolean originalAllowsOthers =
      originalRepresentation != BucketRepresentation.EMPTY &&
      originalRepresentation != BucketRepresentation.SINGLE_SPECIES;
    final boolean removalAllowsOthers =
      removalRepresentation != BucketRepresentation.SINGLE_SPECIES;
    if (originalAllowsOthers) {
      for (final Species species : SPECIES) {
        if (!species.equals(targetSpecies)) {
          final double originalBiomassInKg = testCase.draw(
            oneOf(just(0.0), doubles().min(0.0).max(MAX_BIOMASS_IN_KG)),
            "original." + species
          );
          if (originalBiomassInKg > 0.0) {
            originalBiomassesInKg.put(species, originalBiomassInKg);
            if (removalAllowsOthers) {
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
  }

  private static void checkAddThenSubtractLeavesOriginalContents(
    final Bucket originalBucket,
    final Bucket addedBucket
  ) {
    final Bucket restoredBucket = originalBucket
      .add(addedBucket)
      .subtract(addedBucket);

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

  private static void checkSubtractRefused(
    final Bucket bucket,
    final Bucket disallowedRemovalBucket
  ) {
    assertThatIllegalArgumentException().isThrownBy(() ->
      bucket.subtract(disallowedRemovalBucket)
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

    checkAddThenSubtractLeavesOriginalContents(originalBucket, addedBucket);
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
    if (originalRepresentation == BucketRepresentation.SINGLE_SPECIES) {
      final List<Species> otherSpecies = SPECIES.stream()
        .filter(species -> !species.equals(absentSpecies))
        .toList();
      final Species heldSpecies = testCase.draw(
        sampledFrom(otherSpecies),
        "original.species"
      );
      final double heldBiomassInKg = testCase.draw(
        doubles().min(Double.MIN_VALUE).max(MAX_BIOMASS_IN_KG),
        "original." + heldSpecies
      );
      originalBiomassesInKg.put(heldSpecies, heldBiomassInKg);
      if (removalRepresentation != BucketRepresentation.SINGLE_SPECIES) {
        final double removalBiomassInKg = testCase.draw(
          oneOf(just(0.0), doubles().min(0.0).max(heldBiomassInKg)),
          "removal." + heldSpecies
        );
        if (removalBiomassInKg > 0.0) {
          removalBiomassesInKg.put(heldSpecies, removalBiomassInKg);
        }
      }
    } else {
      drawOtherSpeciesBiomasses(
        testCase,
        absentSpecies,
        originalRepresentation,
        removalRepresentation,
        originalBiomassesInKg,
        removalBiomassesInKg
      );
    }
    final Bucket originalBucket = buildBucket(
      originalBiomassesInKg,
      originalRepresentation
    );
    final Bucket removalBucket = buildBucket(
      removalBiomassesInKg,
      removalRepresentation
    );

    checkSubtractRefused(originalBucket, removalBucket);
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

    checkSubtractRefused(originalBucket, removalBucket);
  }
}
