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

package uk.ac.ox.poseidon.fishing.market;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Factories.selectedBy;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.catches.Factories.catchCategory;
import static uk.ac.ox.poseidon.fishing.catches.Factories.uniformCatchCategoriser;
import static uk.ac.ox.poseidon.fishing.market.Factories.homePortCatchValuation;
import static uk.ac.ox.poseidon.fishing.market.MarketGridTest.market;
import static uk.ac.ox.poseidon.fishing.market.MarketGridTest.marketGrid;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.scopeOf;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.utils.IdSequence;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.reporters.HomePort;
import uk.ac.ox.poseidon.geography.ports.Port;

class HomePortCatchValuationTest {

  private final CatchCategory category = new CatchCategory("C");
  private final Species pricedSpecies = new Species("S1", null, null);
  private final Species unpricedSpecies = new Species("S2", null, null);
  private final AtomicInteger catchesCategorised = new AtomicInteger();
  private final CatchCategoriser catchCategoriser = bucket -> {
    catchesCategorised.incrementAndGet();
    return new CategorisedCatch(Map.of(category, bucket));
  };
  private final Port homePort = mock(Port.class);
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);
  private LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
  private final BiomassMarket market = new BiomassMarket(
    homePort,
    "M",
    CurrencyUnit.EUR,
    new IdSequence("M"),
    mock(EventManager.class)
  );
  private HomePortCatchValuation valuation;

  @BeforeEach
  void setUp() {
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    valuation = valuationOver(market);
  }

  @Test
  void valuesTheCatchAtHomePortPrices() {
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    assertThat(
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    ).isEqualTo(20.0);
  }

  @Test
  void valuesTheCatchAtTheHomePortsMarketWhenAnotherPortSharesItsCell() {
    final Market otherMarket = market(mock(Port.class));
    valuation = valuationOver(market, otherMarket);
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    assertThat(
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    ).isEqualTo(20.0);
  }

  @Test
  void unpricedSpeciesCountAsZero() {
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    final Bucket bucket = Bucket.of(
      Map.of(
        pricedSpecies,
        Biomass.ofKg(10.0),
        unpricedSpecies,
        Biomass.ofKg(30.0)
      )
    );
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
  }

  @Test
  void noPricesAtAllGiveZero() {
    assertThat(
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    ).isEqualTo(0.0);
  }

  @Test
  void aPriceChangeAfterAValuationShowsLater() {
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);
    now = now.plusHours(1);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
    now = now.plusHours(1);
    market.setPrice(category, pricedSpecies, eurosPerKg(3.0), now);
    now = now.plusHours(1);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);
  }

  @Test
  void aPriceChangeInTheSameSecondAsAValuationShows() {
    market.setPrice(
      category,
      pricedSpecies,
      eurosPerKg(2.0),
      now.minusHours(1)
    );
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
    market.setPrice(category, pricedSpecies, eurosPerKg(3.0), now);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);
  }

  @Test
  void aChangeOfHomePortShows() {
    final Port otherPort = mock(Port.class);
    final BiomassMarket otherMarket = new BiomassMarket(
      otherPort,
      "N",
      CurrencyUnit.EUR,
      new IdSequence("N"),
      mock(EventManager.class)
    );
    valuation = valuationOver(market, otherMarket);
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    otherMarket.setPrice(category, pricedSpecies, eurosPerKg(3.0), now);
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);
    now = now.plusHours(1);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
    when(vessel.getHomePort()).thenReturn(Optional.of(otherPort));
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);
  }

  @Test
  void eachVesselsValuationValuesAtItsOwnHomePort() {
    final Port otherPort = mock(Port.class);
    final BiomassMarket otherMarket = new BiomassMarket(
      otherPort,
      "N",
      CurrencyUnit.EUR,
      new IdSequence("N"),
      mock(EventManager.class)
    );
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    otherMarket.setPrice(category, pricedSpecies, eurosPerKg(3.0), now);
    valuation = valuationOver(market, otherMarket);
    when(otherVessel.getHomePort()).thenReturn(Optional.of(otherPort));
    final HomePortCatchValuation otherValuation = valuationOver(
      otherVessel,
      market,
      otherMarket
    );
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);
    now = now.plusHours(1);
    assertThat(
      valuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
    assertThat(
      otherValuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);
  }

  @Test
  void valuesCatchUsingEachVesselsCurrentGearCategory() {
    final var trawlCategory = new CatchCategory("Fresh");
    final var seineCategory = new CatchCategory("Bait");
    market.setPrice(trawlCategory, pricedSpecies, eurosPerKg(2.0), now);
    market.setPrice(seineCategory, pricedSpecies, eurosPerKg(3.0), now);
    when(otherVessel.getHomePort()).thenReturn(Optional.of(homePort));
    when(vessel.getAttributes()).thenReturn(Map.of("main_fishing_gear", "OTB"));
    when(otherVessel.getAttributes()).thenReturn(
      Map.of("main_fishing_gear", "PS")
    );
    final var factory = homePortCatchValuation(
      selectedBy(
        "main_fishing_gear",
        entry("OTB", uniformCatchCategoriser(catchCategory("Fresh"))),
        entry("PS", uniformCatchCategoriser(catchCategory("Bait")))
      ),
      globally(marketGrid(market))
    );
    final var scope = scopeOf(vessel);
    final var trawlValuation = resolve(factory, scope).get();
    final var seineValuation = resolve(factory, scopeOf(otherVessel)).get();
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);

    assertThat(
      trawlValuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(20.0);
    assertThat(
      seineValuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);

    when(vessel.getAttributes()).thenReturn(Map.of("main_fishing_gear", "PS"));
    scope.reselectComponents();

    assertThat(
      trawlValuation.forCurrentCircumstances().applyAsDouble(bucket)
    ).isEqualTo(30.0);
  }

  @Test
  void throwsWithoutAHomePort() {
    when(vessel.getHomePort()).thenReturn(Optional.empty());
    assertThatThrownBy(() ->
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("has no modelled home port");
  }

  @Test
  void throwsWithoutAMarketForTheHomePort() {
    valuation = valuationOver(market(mock(Port.class)));
    assertThatThrownBy(() ->
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    ).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void throwsWithMoreThanOneMarketForTheHomePort() {
    final BiomassMarket otherMarket = new BiomassMarket(
      homePort,
      "N",
      CurrencyUnit.EUR,
      new IdSequence("N"),
      mock(EventManager.class)
    );
    valuation = valuationOver(market, otherMarket);
    assertThatThrownBy(() ->
      valuation
        .forCurrentCircumstances()
        .applyAsDouble(Bucket.of(pricedSpecies, 10.0))
    ).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void keepsTheValuesOfCatchesFromOnePickToTheNext() {
    market.setPrice(category, pricedSpecies, eurosPerKg(2.0), now);
    final Bucket bucket = Bucket.of(pricedSpecies, 10.0);
    now = now.plusHours(1);
    valuation.forCurrentCircumstances().applyAsDouble(bucket);
    valuation.forCurrentCircumstances().applyAsDouble(bucket);

    assertThat(catchesCategorised).hasValue(1);
  }

  private HomePortCatchValuation valuationOver(final Market... markets) {
    return valuationOver(vessel, markets);
  }

  private HomePortCatchValuation valuationOver(
    final Vessel sellingVessel,
    final Market... markets
  ) {
    return new HomePortCatchValuation(
      () -> new HomePort().apply(sellingVessel, null),
      () -> catchCategoriser,
      marketGrid(markets)
    );
  }

  private static Price eurosPerKg(final double amount) {
    return new Price(Money.of(CurrencyUnit.EUR, amount), KILOGRAM);
  }
}
