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

import static com.google.common.collect.ImmutableList.toImmutableList;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for the same {@link MarketPrice}s at every
 * {@link BiomassMarket} of {@link #markets}: one per market and entry in
 * {@link #priceEntries}. Built via {@link Factories#uniformMarketPrices}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class UniformMarketPricesFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  List<MarketPrice>
> {

  private final Factory<? super S, ? extends Markets> markets;
  private final Factory<? super S, ? extends List<PriceEntry>> priceEntries;

  @Override
  protected List<MarketPrice> newInstance(final S scope) {
    final List<PriceEntry> priceEntries = resolve(
      this.priceEntries,
      scope
    ).get();
    return resolve(markets, scope)
      .get()
      .stream()
      .filter(BiomassMarket.class::isInstance)
      .map(BiomassMarket.class::cast)
      .flatMap(market ->
        priceEntries
          .stream()
          .map(priceEntry -> new MarketPrice(market, priceEntry))
      )
      .collect(toImmutableList());
  }
}
