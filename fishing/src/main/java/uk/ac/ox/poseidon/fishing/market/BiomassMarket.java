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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableMap.toImmutableMap;
import static java.math.RoundingMode.HALF_EVEN;

import com.google.common.collect.MapMaker;
import com.google.common.collect.Maps;
import java.time.LocalDateTime;
import java.util.*;
import java.util.Map.Entry;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import lombok.Value;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import uk.ac.ox.poseidon.biology.Content;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.buckets.BucketBuilder;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.core.utils.IdSequence;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * A {@link Market} with prices keyed by (catch category, species), with a
 * fallback lookup via {@link Species#covers}, all in the market's
 * {@link #currencyUnit}. A market starts with no prices:
 * they are set through {@link #setPrice}, e.g. by {@link MarketPrice#apply}.
 * Selling a catch splits it into what has a price (sold, broadcast as a
 * {@link Sale}) and what doesn't (left in the sale's {@code unsold} catch).
 */
@Getter
@ToString
public class BiomassMarket implements Market {

  private final Port port;
  private final String code;
  /** The currency every price at this market is in. */
  private final CurrencyUnit currencyUnit;

  // Linked, so that prices are listed in the order they were first set,
  // rather than that of their keys' hash codes
  @Getter(AccessLevel.NONE)
  private final Map<CatchCategory, Map<Species, Price>> prices;

  // Cache resolved prices (including misses) to avoid repeated covers() scans.
  @Getter(AccessLevel.NONE)
  private final Map<CatchCategory, Map<Species, Optional<Price>>> priceCache =
    new HashMap<>();

  @Getter(AccessLevel.NONE)
  @ToString.Exclude
  private final Map<CatchCategoriser, Map<Bucket, Money>> quotesByCategoriser =
    new IdentityHashMap<>();

  // Absent until the first price is set.
  @Getter(AccessLevel.NONE)
  private LocalDateTime lastPriceChangeDateTime;

  private final IdSequence saleIds;
  private final EventPublisher eventPublisher;

  BiomassMarket(
    final Port port,
    final String code,
    final CurrencyUnit currencyUnit,
    final IdSequence saleIds,
    final EventPublisher eventPublisher
  ) {
    this.port = port;
    this.code = code;
    this.currencyUnit = checkNotNull(currencyUnit);
    this.prices = new LinkedHashMap<>();
    this.saleIds = checkNotNull(saleIds);
    this.eventPublisher = eventPublisher;
  }

  /**
   * Splits {@code categorisedCatch} into sold items (priced via
   * {@link #getPrice}) and unsold remainder (no price for that category, or
   * that species within it), broadcasts the resulting {@link Sale} on
   * {@link #eventPublisher}, and returns it.
   */
  @Override
  public Sale sell(
    final Vessel vessel,
    final CategorisedCatch categorisedCatch,
    final LocalDateTime dateTime
  ) {
    return completeSale(vessel, priceCatch(categorisedCatch), dateTime);
  }

  @Override
  public Sale sellAll(
    final Vessel vessel,
    final CategorisedCatch categorisedCatch,
    final LocalDateTime dateTime
  ) {
    final PricedCatch pricedCatch = priceCatch(categorisedCatch);
    final CategorisedCatch unsold = pricedCatch.getUnsold();
    if (!unsold.isEmpty()) {
      final StringJoiner quantities = new StringJoiner(", ");
      unsold.getBuckets().forEach((category, bucket) ->
        bucket.forEach((species, biomass) -> {
          if (biomass.asKg() > 0.0) {
            quantities.add(
              "%s (%s): %s kg".formatted(
                species,
                category.getCode(),
                biomass.asKg()
              )
            );
          }
        })
      );
      throw new IllegalStateException(
        "Cannot land catch at market %s on %s. No price for %s.".formatted(
          code,
          dateTime,
          quantities
        )
      );
    }
    return completeSale(vessel, pricedCatch, dateTime);
  }

  private Sale completeSale(
    final Vessel vessel,
    final PricedCatch pricedCatch,
    final LocalDateTime dateTime
  ) {
    final Sale sale = new Sale(
      dateTime,
      saleIds.nextId(),
      this,
      vessel,
      pricedCatch.getItems(),
      pricedCatch.getUnsold()
    );
    eventPublisher.broadcast(sale);
    return sale;
  }

  @Override
  public Money quote(final CategorisedCatch categorisedCatch) {
    return calculateQuote(categorisedCatch);
  }

  /**
   * Reuses a quote for the same immutable bucket and categoriser while the
   * market's prices hold. The categoriser must sort the same bucket the same way.
   */
  @Override
  public Money quote(
    final Bucket bucket,
    final CatchCategoriser catchCategoriser
  ) {
    final Map<Bucket, Money> quotesByCatch =
      quotesByCategoriser.computeIfAbsent(catchCategoriser, _ ->
        new MapMaker().concurrencyLevel(1).weakKeys().makeMap()
      );
    final Money rememberedQuote = quotesByCatch.get(bucket);
    final Money quote;
    if (rememberedQuote == null) {
      quote = calculateQuote(catchCategoriser.apply(bucket));
      quotesByCatch.put(bucket, quote);
    } else {
      quote = rememberedQuote;
    }
    return quote;
  }

  private Money calculateQuote(final CategorisedCatch categorisedCatch) {
    final double[] unroundedQuoteAmount = { 0.0 };
    matchCatchEntriesToPrices(
      categorisedCatch,
      (_, _, content, price) ->
        unroundedQuoteAmount[0] += price.valueAsDouble(content),
      (_, _, _) -> {}
    );
    return Money.of(currencyUnit, unroundedQuoteAmount[0], HALF_EVEN);
  }

  private PricedCatch priceCatch(final CategorisedCatch categorisedCatch) {
    final List<Sale.Item> items = new ArrayList<>();
    final Map<CatchCategory, BucketBuilder> unsoldCatchByCategory =
      new LinkedHashMap<>();
    matchCatchEntriesToPrices(
      categorisedCatch,
      (catchCategory, species, content, price) ->
        items.add(new Sale.Item(catchCategory, species, content, price)),
      (catchCategory, species, content) ->
        unsoldCatchByCategory
          .computeIfAbsent(catchCategory, _ -> Bucket.newBuilder())
          .add(species, content)
    );
    final CategorisedCatch unsold = unsoldCatchByCategory.isEmpty()
      ? CategorisedCatch.empty()
      : new CategorisedCatch(
          unsoldCatchByCategory
            .entrySet()
            .stream()
            .collect(
              toImmutableMap(Entry::getKey, entry -> entry.getValue().build())
            )
        );
    return new PricedCatch(items, unsold);
  }

  private void matchCatchEntriesToPrices(
    final CategorisedCatch categorisedCatch,
    final PricedCatchEntryConsumer pricedCatchEntryConsumer,
    final UnpricedCatchEntryConsumer unpricedCatchEntryConsumer
  ) {
    categorisedCatch.getBuckets().forEach((catchCategory, bucket) ->
      bucket.forEach((species, content) -> {
        if (content.asKg() > 0.0) {
          final Optional<Price> price = getPrice(catchCategory, species);
          if (price.isPresent()) {
            pricedCatchEntryConsumer.accept(
              catchCategory,
              species,
              content,
              price.get()
            );
          } else {
            unpricedCatchEntryConsumer.accept(catchCategory, species, content);
          }
        }
      })
    );
  }

  /**
   * @return this market's prices, by catch category then species, as a
   *         read-only view
   */
  public Map<CatchCategory, Map<Species, Price>> getPrices() {
    return Collections.unmodifiableMap(
      Maps.transformValues(prices, Collections::unmodifiableMap)
    );
  }

  /**
   * Iterates prices without exposing the mutable backing maps.
   */
  public void forEachPrice(final PriceConsumer consumer) {
    prices.forEach((catchCategory, pricePerSpecies) ->
      pricePerSpecies.forEach((species, price) ->
        consumer.accept(catchCategory, species, price)
      )
    );
  }

  /**
   * @return this market's price for {@code species} under
   *         {@code catchCategory}: a direct match if one is set, otherwise the
   *         first priced species whose {@link Species#covers} the requested
   *         species, otherwise empty
   */
  public Optional<Price> getPrice(
    final CatchCategory catchCategory,
    final Species species
  ) {
    final Map<Species, Price> pricePerSpecies = prices.get(catchCategory);
    return pricePerSpecies == null
      ? Optional.empty()
      : priceCache
          .computeIfAbsent(catchCategory, key -> new HashMap<>())
          .computeIfAbsent(species, key -> resolvePrice(pricePerSpecies, key));
  }

  /** @return when this market's prices last changed, if they have */
  public Optional<LocalDateTime> getLastPriceChangeDateTime() {
    return Optional.ofNullable(lastPriceChangeDateTime);
  }

  /**
   * Sets (or replaces) this market's price for {@code species} under
   * {@code catchCategory}.
   *
   * @param dateTime when the price changes
   * @throws IllegalArgumentException if {@code price} is not in this market's
   *                                  {@link #currencyUnit}
   */
  public void setPrice(
    final CatchCategory catchCategory,
    final Species species,
    final Price price,
    final LocalDateTime dateTime
  ) {
    checkCurrencyUnit(price);
    prices
      .computeIfAbsent(catchCategory, k -> new LinkedHashMap<>())
      .put(species, price);
    priceCache.remove(catchCategory);
    quotesByCategoriser.clear();
    lastPriceChangeDateTime = dateTime;
  }

  /**
   * @throws IllegalArgumentException if {@code price} is not in this market's
   *                                  {@link #currencyUnit}
   */
  void checkCurrencyUnit(final Price price) {
    final CurrencyUnit priceCurrencyUnit = price.getAmount().getCurrencyUnit();
    checkArgument(
      priceCurrencyUnit.equals(currencyUnit),
      "Market %s trades in %s, not %s.",
      code,
      currencyUnit,
      priceCurrencyUnit
    );
  }

  private Optional<Price> resolvePrice(
    final Map<Species, Price> pricePerSpecies,
    final Species species
  ) {
    // Try direct match first, then fall back to a covers() scan.
    return Optional.ofNullable(pricePerSpecies.get(species)).or(() ->
      pricePerSpecies
        .entrySet()
        .stream()
        .filter(entry -> entry.getKey().covers(species))
        .map(Entry::getValue)
        .findFirst()
    );
  }

  @Value
  private static final class PricedCatch {

    List<Sale.Item> items;
    CategorisedCatch unsold;
  }

  @FunctionalInterface
  private interface PricedCatchEntryConsumer {
    void accept(
      final CatchCategory catchCategory,
      final Species species,
      final Content content,
      final Price price
    );
  }

  @FunctionalInterface
  private interface UnpricedCatchEntryConsumer {
    void accept(
      final CatchCategory catchCategory,
      final Species species,
      final Content content
    );
  }

  /**
   * Receives one (catch category, species, price) triple, as passed to
   * {@link #forEachPrice}.
   */
  @FunctionalInterface
  public interface PriceConsumer {
    /**
     * @param catchCategory the category the price applies to
     * @param species       the species the price applies to
     * @param price         the price
     */
    void accept(CatchCategory catchCategory, Species species, Price price);
  }
}
