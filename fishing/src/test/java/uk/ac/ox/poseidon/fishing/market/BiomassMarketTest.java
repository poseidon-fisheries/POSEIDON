/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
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

class BiomassMarketTest {

  private static final LocalDateTime DATE_TIME = LocalDateTime.of(
    2026,
    1,
    1,
    0,
    0
  );

  @Test
  void getPriceResolvesCoveringSpeciesAndInvalidatesMissCacheOnSetPrice() {
    final CatchCategory category = new CatchCategory("C1");
    final Species baseSpecies = new Species("S", null, null);
    final Species juvenileSpecies = new Species("S", "J", null);
    final Species missingSpecies = new Species("T", null, null);

    final Price basePrice = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 2.0),
      KILOGRAM
    );
    final Price missingPrice = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 3.0),
      KILOGRAM
    );

    final Map<Species, Price> pricesBySpecies = new HashMap<>();
    pricesBySpecies.put(baseSpecies, basePrice);

    final Map<CatchCategory, Map<Species, Price>> prices = new HashMap<>();
    prices.put(category, pricesBySpecies);

    final BiomassMarket market = marketWithPrices("M1", prices);

    assertThat(market.getPrice(category, juvenileSpecies)).contains(basePrice);
    assertThat(market.getPrice(category, missingSpecies)).isEmpty();

    market.setPrice(category, missingSpecies, missingPrice, DATE_TIME);

    assertThat(market.getPrice(category, missingSpecies)).contains(
      missingPrice
    );
  }

  @Test
  void forEachPriceIteratesAllEntries() {
    final CatchCategory firstCategory = new CatchCategory("C1");
    final CatchCategory secondCategory = new CatchCategory("C2");
    final Species firstSpecies = new Species("S1", null, null);
    final Species secondSpecies = new Species("S2", null, null);

    final Price firstPrice = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 2.0),
      KILOGRAM
    );
    final Price secondPrice = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 3.0),
      KILOGRAM
    );

    final Map<CatchCategory, Map<Species, Price>> prices = new HashMap<>();
    prices.put(firstCategory, Map.of(firstSpecies, firstPrice));
    prices.put(secondCategory, Map.of(secondSpecies, secondPrice));

    final BiomassMarket market = marketWithPrices("M2", prices);

    final Set<String> seen = new HashSet<>();
    market.forEachPrice((category, species, price) ->
      seen.add(category.getCode() + ":" + species.getCode() + ":" + price)
    );

    assertThat(seen).containsExactlyInAnyOrder(
      "C1:S1:" + firstPrice,
      "C2:S2:" + secondPrice
    );
  }

  @Test
  void sellFallsBackToGenericPriceWithoutMutatingStoredPriceMap() {
    final CatchCategory category = new CatchCategory("C1");
    final Species genericSpecies = new Species("S", null, null);
    final Species stagedSpecies = new Species("S", "juvenile", null);
    final Price genericPrice = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 2.0),
      KILOGRAM
    );

    final Map<Species, Price> pricesBySpecies = new HashMap<>();
    pricesBySpecies.put(genericSpecies, genericPrice);

    final Map<CatchCategory, Map<Species, Price>> prices = new HashMap<>();
    prices.put(category, pricesBySpecies);

    final BiomassMarket market = marketWithPrices("M3", prices);

    final Set<Species> initialKeys = new HashSet<>(
      market.getPrices().get(category).keySet()
    );
    final Sale sale = market.sell(
      vesselWithAHomePort(),
      new CategorisedCatch(Map.of(category, Bucket.of(stagedSpecies, 10.0))),
      LocalDateTime.of(2026, 1, 1, 0, 0)
    );

    assertThat(sale.getUnsold().isEmpty()).isTrue();
    assertThat(sale.getItems()).hasSize(1);
    assertThat(sale.getItems().getFirst().getSpecies()).isEqualTo(
      stagedSpecies
    );
    assertThat(sale.getItems().getFirst().getPrice()).isEqualTo(genericPrice);
    assertThat(
      market.getPrices().get(category).keySet()
    ).containsExactlyInAnyOrderElementsOf(initialKeys);
    assertThat(market.getPrices().get(category)).doesNotContainKey(
      stagedSpecies
    );
  }

  @Test
  void quotesWhatTheSaleWouldMakeWithoutBroadcasting() {
    final CatchCategory pricedCategory = new CatchCategory("C1");
    final CatchCategory unpricedCategory = new CatchCategory("C2");
    final Species pricedSpecies = new Species("S1", null, null);
    final Species coveredSpecies = new Species("S1", "juvenile", null);
    final Species unpricedSpecies = new Species("S2", null, null);
    final EventManager eventManager = mock(EventManager.class);
    final BiomassMarket market = new BiomassMarket(
      testPort("P1"),
      "M4",
      CurrencyUnit.EUR,
      new IdSequence("M4"),
      eventManager
    );
    market.setPrice(pricedCategory, pricedSpecies, eurosPerKg(1.00), DATE_TIME);
    final CategorisedCatch categorisedCatch = new CategorisedCatch(
      Map.of(
        pricedCategory,
        Bucket.of(
          Map.of(
            pricedSpecies,
            Biomass.ofKg(10.334),
            coveredSpecies,
            Biomass.ofKg(5.334),
            unpricedSpecies,
            Biomass.ofKg(20.0)
          )
        ),
        unpricedCategory,
        Bucket.of(pricedSpecies, 30.0)
      )
    );

    final Money quote = market.quote(categorisedCatch);

    verifyNoInteractions(eventManager);
    // Each line rounds to the cent before adding up: 10.33 + 5.33 = 15.66.
    assertThat(quote).isEqualTo(Money.of(CurrencyUnit.EUR, 15.66));
    assertThat(quote).isEqualTo(saleTotal(market, categorisedCatch));
  }

  @Test
  void quotesNothingForAnEmptyCatch() {
    final BiomassMarket market = marketWithPrices("M5", Map.of());

    assertThat(market.quote(CategorisedCatch.empty())).isEqualTo(
      Money.zero(CurrencyUnit.EUR)
    );
  }

  @Test
  void roundsAQuoteAndSaleConsistentlyAtAHalfCentTie() {
    final CatchCategory category = new CatchCategory("C1");
    final Species species = new Species("S1", null, null);
    final BiomassMarket market = marketWithPrices(
      "M8",
      Map.of(category, Map.of(species, eurosPerKg(1.0)))
    );
    final CategorisedCatch categorisedCatch = new CategorisedCatch(
      Map.of(category, Bucket.of(species, 0.625))
    );
    final Money expectedTotal = Money.ofMinor(CurrencyUnit.EUR, 62);

    final Sale sale = market.sell(
      vesselWithAHomePort(),
      categorisedCatch,
      DATE_TIME
    );
    final Money quote = market.quote(categorisedCatch);

    assertThat(sale.getItems())
      .singleElement()
      .extracting(Sale.Item::getSaleValue)
      .isEqualTo(expectedTotal);
    assertThat(sale.summary()).containsEntry(CurrencyUnit.EUR, expectedTotal);
    assertThat(quote).isEqualTo(expectedTotal);
  }

  @Test
  void quotesAtTheNewPriceAfterAPriceChange() {
    final CatchCategory category = new CatchCategory("C1");
    final Species species = new Species("S1", null, null);
    final BiomassMarket market = marketWithPrices(
      "M8",
      Map.of(category, Map.of(species, eurosPerKg(2.0)))
    );
    final Bucket bucket = Bucket.of(species, 10.0);
    final CatchCategoriser catchCategoriser = catchBucket ->
      new CategorisedCatch(Map.of(category, catchBucket));

    assertThat(market.quote(bucket, catchCategoriser)).isEqualTo(
      Money.of(CurrencyUnit.EUR, 20.0)
    );

    market.setPrice(category, species, eurosPerKg(3.0), DATE_TIME);

    assertThat(market.quote(bucket, catchCategoriser)).isEqualTo(
      Money.of(CurrencyUnit.EUR, 30.0)
    );
  }

  @Test
  void quotesTheSameBucketAccordingToEachCategoriser() {
    final CatchCategory firstCategory = new CatchCategory("C1");
    final CatchCategory secondCategory = new CatchCategory("C2");
    final Species species = new Species("S1", null, null);
    final BiomassMarket market = marketWithPrices(
      "M8",
      Map.of(
        firstCategory,
        Map.of(species, eurosPerKg(2.0)),
        secondCategory,
        Map.of(species, eurosPerKg(3.0))
      )
    );
    final Bucket bucket = Bucket.of(species, 10.0);
    final CatchCategoriser firstCategoriser = catchBucket ->
      new CategorisedCatch(Map.of(firstCategory, catchBucket));
    final CatchCategoriser secondCategoriser = catchBucket ->
      new CategorisedCatch(Map.of(secondCategory, catchBucket));

    final Money firstQuote = market.quote(bucket, firstCategoriser);
    final Money secondQuote = market.quote(bucket, secondCategoriser);

    assertThat(firstQuote).isEqualTo(Money.of(CurrencyUnit.EUR, 20.0));
    assertThat(secondQuote).isEqualTo(Money.of(CurrencyUnit.EUR, 30.0));
  }

  @Test
  void pricesCannotBeChangedThroughGetPrices() {
    final CatchCategory category = new CatchCategory("C1");
    final Species species = new Species("S1", null, null);
    final Price price = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 2.0),
      KILOGRAM
    );
    final BiomassMarket market = marketWithPrices(
      "M5",
      Map.of(category, Map.of(species, price))
    );

    assertThatThrownBy(() -> market.getPrices().remove(category)).isInstanceOf(
      UnsupportedOperationException.class
    );
    assertThatThrownBy(() ->
      market.getPrices().get(category).remove(species)
    ).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void remembersWhenItsPricesLastChanged() {
    final CatchCategory category = new CatchCategory("C1");
    final Species species = new Species("S1", null, null);
    final Price price = new Price(
      BigMoney.of(CurrencyUnit.of("EUR"), 2.0),
      KILOGRAM
    );
    final BiomassMarket market = new BiomassMarket(
      testPort("P1"),
      "M6",
      CurrencyUnit.EUR,
      new IdSequence("M6"),
      mock(EventManager.class)
    );

    assertThat(market.getLastPriceChangeDateTime()).isEmpty();
    market.setPrice(category, species, price, DATE_TIME);
    assertThat(market.getLastPriceChangeDateTime()).contains(DATE_TIME);
    market.setPrice(category, species, price, DATE_TIME.plusDays(1));
    assertThat(market.getLastPriceChangeDateTime()).contains(
      DATE_TIME.plusDays(1)
    );
  }

  @Test
  void refusesAPriceInAnotherCurrency() {
    final BiomassMarket market = marketWithPrices("M7", Map.of());
    final Price price = new Price(
      BigMoney.of(CurrencyUnit.of("USD"), 2.0),
      KILOGRAM
    );

    assertThatThrownBy(() ->
      market.setPrice(
        new CatchCategory("C1"),
        new Species("S1", null, null),
        price,
        DATE_TIME
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("Market M7 trades in EUR, not USD.");
    assertThat(market.getPrices()).isEmpty();
    assertThat(market.getLastPriceChangeDateTime()).isEmpty();
  }

  private static Price eurosPerKg(final double amount) {
    return new Price(BigMoney.of(CurrencyUnit.EUR, amount), KILOGRAM);
  }

  private static Vessel vesselWithAHomePort() {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getHomePort()).thenReturn(Optional.of(testPort("HOME")));
    return vessel;
  }

  private static Money saleTotal(
    final BiomassMarket market,
    final CategorisedCatch categorisedCatch
  ) {
    return market
      .sell(vesselWithAHomePort(), categorisedCatch, DATE_TIME)
      .summary()
      .getOrDefault(CurrencyUnit.EUR, Money.zero(CurrencyUnit.EUR));
  }

  private static BiomassMarket marketWithPrices(
    final String code,
    final Map<CatchCategory, Map<Species, Price>> prices
  ) {
    final BiomassMarket market = new BiomassMarket(
      testPort("P1"),
      code,
      CurrencyUnit.EUR,
      new IdSequence(code),
      mock(EventManager.class)
    );
    prices.forEach((category, pricesBySpecies) ->
      pricesBySpecies.forEach((species, price) ->
        market.setPrice(category, species, price, DATE_TIME)
      )
    );
    return market;
  }

  @Test
  void sellLeavesACategoryWithoutPricesUnsold() {
    final CatchCategory unpricedCategory = new CatchCategory("C2");
    final Species species = new Species("S1", null, null);
    final BiomassMarket market = newMarket(mock(EventManager.class));

    final Sale sale = market.sell(
      vesselWithAHomePort(),
      new CategorisedCatch(Map.of(unpricedCategory, Bucket.of(species, 30.0))),
      DATE_TIME
    );

    assertThat(sale.getItems()).isEmpty();
    assertThat(sale.getUnsold().getBuckets()).containsOnlyKeys(
      unpricedCategory
    );
    assertThat(sale.getUnsold().getBuckets())
      .extractingByKey(unpricedCategory)
      .satisfies(bucket -> assertThat(bucket.getKg(species)).isEqualTo(30.0));
  }

  @Test
  void sellLeavesASpeciesWithoutAPriceUnsoldAndSellsTheRest() {
    final CatchCategory category = new CatchCategory("C1");
    final Species priced = new Species("S1", null, null);
    final Species unpriced = new Species("S2", null, null);
    final BiomassMarket market = newMarket(mock(EventManager.class));
    market.setPrice(category, priced, eurosPerKg(2.0), DATE_TIME);

    final Sale sale = market.sell(
      vesselWithAHomePort(),
      new CategorisedCatch(
        Map.of(
          category,
          Bucket.of(
            Map.of(priced, Biomass.ofKg(10.0), unpriced, Biomass.ofKg(4.0))
          )
        )
      ),
      DATE_TIME
    );

    assertThat(sale.getItems())
      .extracting(Sale.Item::getSpecies)
      .containsExactly(priced);
    assertThat(sale.getUnsold().getBuckets())
      .extractingByKey(category)
      .satisfies(bucket -> {
        assertThat(bucket.getKg(unpriced)).isEqualTo(4.0);
        assertThat(bucket.getKg(priced)).isZero();
      });
  }

  @Test
  void sellIgnoresASpeciesWithoutBiomassInAPricedCategory() {
    final CatchCategory category = new CatchCategory("C1");
    final Species priced = new Species("S1", null, null);
    final Species empty = new Species("S2", null, null);
    final BiomassMarket market = newMarket(mock(EventManager.class));
    market.setPrice(category, priced, eurosPerKg(2.0), DATE_TIME);

    final Sale sale = market.sell(
      vesselWithAHomePort(),
      new CategorisedCatch(
        Map.of(
          category,
          Bucket.of(
            Map.of(priced, Biomass.ofKg(10.0), empty, Biomass.ofKg(0.0))
          )
        )
      ),
      DATE_TIME
    );

    assertThat(sale.getItems())
      .extracting(Sale.Item::getSpecies)
      .containsExactly(priced);
    assertThat(sale.getUnsold().isEmpty()).isTrue();
  }

  @Test
  void aSaleTakesItsIdFromTheMarketsSaleIds() {
    final BiomassMarket market = new BiomassMarket(
      testPort("P1"),
      "M7",
      CurrencyUnit.EUR,
      new IdSequence("SALE-"),
      mock(EventManager.class)
    );

    final Sale firstSale = market.sell(
      vesselWithAHomePort(),
      CategorisedCatch.empty(),
      DATE_TIME
    );
    final Sale secondSale = market.sell(
      vesselWithAHomePort(),
      CategorisedCatch.empty(),
      DATE_TIME
    );

    assertThat(firstSale.getId()).isEqualTo("SALE-0");
    assertThat(secondSale.getId()).isEqualTo("SALE-1");
  }

  @Test
  void sellBroadcastsTheSale() {
    final EventManager eventManager = mock(EventManager.class);
    final BiomassMarket market = newMarket(eventManager);

    final Sale sale = market.sell(
      vesselWithAHomePort(),
      CategorisedCatch.empty(),
      DATE_TIME
    );

    verify(eventManager).broadcast(sale);
  }

  private static BiomassMarket newMarket(final EventManager eventManager) {
    return new BiomassMarket(
      testPort("P1"),
      "M5",
      CurrencyUnit.EUR,
      new IdSequence("M5"),
      eventManager
    );
  }
}
