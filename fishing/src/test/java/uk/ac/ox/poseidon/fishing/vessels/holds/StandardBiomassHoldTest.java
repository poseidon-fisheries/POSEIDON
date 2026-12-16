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

package uk.ac.ox.poseidon.fishing.vessels.holds;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.quantity.Quantities.getQuantity;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.catches.Factories.catchCategory;
import static uk.ac.ox.poseidon.fishing.catches.Factories.uniformCatchCategoriser;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.scopeOf;
import static uk.ac.ox.poseidon.fishing.vessels.holds.Factories.infiniteBiomassHold;
import static uk.ac.ox.poseidon.fishing.vessels.holds.Factories.standardBiomassHold;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSelector;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

final class StandardBiomassHoldTest {

  private static final CatchCategory CATEGORY = new CatchCategory("C");
  private static final Species SPECIES = new Species("S", null, null);

  private final Vessel trawler = mock(Vessel.class);
  private final Vessel seiner = mock(Vessel.class);
  private final StandardBiomassHold hold = new StandardBiomassHold(
    () -> bucket -> new CategorisedCatch(Map.of(CATEGORY, bucket)),
    10.0
  );

  private static CategorisedCatch kg(final double kg) {
    return new CategorisedCatch(Map.of(CATEGORY, Bucket.of(SPECIES, kg)));
  }

  static Stream<
    Factory<? super AgentScope<Vessel>, ? extends BiomassHold>
  > holdFactoriesWithGearCategoriser() {
    final ComponentSelector<Vessel, CatchCategoriser> catchCategoriser =
      selectedBy(
        "main_fishing_gear",
        entry("OTB", uniformCatchCategoriser(catchCategory("Fresh"))),
        entry("PS", uniformCatchCategoriser(catchCategory("Bait")))
      );
    return Stream.of(
      infiniteBiomassHold(catchCategoriser),
      standardBiomassHold(globally(getQuantity(10, KILOGRAM)), catchCategoriser)
    );
  }

  @ParameterizedTest
  @MethodSource("holdFactoriesWithGearCategoriser")
  void sortsCatchUsingEachVesselsCurrentGearCategory(
    final Factory<? super AgentScope<Vessel>, ? extends BiomassHold> factory
  ) {
    when(trawler.getAttributes()).thenReturn(
      Map.of("main_fishing_gear", "OTB")
    );
    when(seiner.getAttributes()).thenReturn(Map.of("main_fishing_gear", "PS"));
    final var trawlerScope = scopeOf(trawler);
    final var trawlerHold = resolve(factory, trawlerScope).get();
    final var seinerHold = resolve(factory, scopeOf(seiner)).get();
    final Bucket bucket = Bucket.of(SPECIES, 2);
    final var freshCategory = new CatchCategory("Fresh");
    final var baitCategory = new CatchCategory("Bait");

    trawlerHold.addContent(bucket);
    seinerHold.addContent(bucket);

    assertThat(trawlerHold.getContent().getBuckets()).containsExactly(
      entry(freshCategory, bucket)
    );
    assertThat(seinerHold.getContent().getBuckets()).containsExactly(
      entry(baitCategory, bucket)
    );

    when(trawler.getAttributes()).thenReturn(Map.of("main_fishing_gear", "PS"));
    trawlerScope.reselectComponents();
    trawlerHold.addContent(bucket);

    assertThat(trawlerHold.getContent().getBuckets()).containsOnly(
      entry(freshCategory, bucket),
      entry(baitCategory, bucket)
    );
    assertThat(
      trawlerHold.getCatchCategoriser().apply(bucket).getBuckets()
    ).containsExactly(entry(baitCategory, bucket));
  }

  @Test
  void acceptsRoundingWithinTheRelativeMargin() {
    hold.addContent(kg(6.0));
    hold.addContent(kg(4.000000005));

    assertThat(hold.getContent().getTotalBiomassInKg()).isEqualTo(10.000000005);
  }

  @Test
  void rejectsContentBeyondItsCapacityAndReportsTheCause() {
    hold.addContent(kg(6.0));

    assertThatThrownBy(() -> hold.addContent(kg(5.5)))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("5.5 kg")
      .hasMessageContaining("6.0 kg")
      .hasMessageContaining("10.0 kg")
      .hasMessageContaining("sorting");
    assertThat(hold.getContent().getTotalBiomassInKg()).isEqualTo(6.0);
  }

  @Test
  void rejectsContentBeyondRelativeMarginWithoutChangingContent() {
    hold.addContent(kg(6.0));

    assertThatThrownBy(() -> hold.addContent(kg(4.000001))).isInstanceOf(
      IllegalStateException.class
    );
    assertThat(hold.getContent().getTotalBiomassInKg()).isEqualTo(6.0);
  }

  @Test
  void aZeroCapacityHoldRejectsAnyPositiveCatch() {
    final Hold emptyHold = new StandardBiomassHold(
      () -> bucket -> new CategorisedCatch(Map.of(CATEGORY, bucket)),
      0
    );

    assertThatThrownBy(() -> emptyHold.addContent(kg(0.000001))).isInstanceOf(
      IllegalStateException.class
    );
    assertThat(emptyHold.isEmpty()).isTrue();
  }

  @Test
  void anInfiniteHoldAcceptsCatchWithoutAFiniteLimit() {
    final Hold infiniteHold = new InfiniteBiomassHold(
      () -> bucket -> new CategorisedCatch(Map.of(CATEGORY, bucket))
    );

    infiniteHold.addContent(kg(1e100));
    infiniteHold.addContent(Bucket.of(SPECIES, 1e100));

    assertThat(infiniteHold.getContent().getTotalBiomassInKg()).isEqualTo(
      2e100
    );
  }
}
