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

import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.CurrencyUnit;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.core.utils.IdSequence;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * A {@link SimulationLevelFactory} that builds {@link Markets} with one
 * {@link BiomassMarket} per port in {@link #ports}, without prices, all trading
 * in the currency whose code is {@link #currencyCode}, built via
 * {@link Factories#oneBiomassMarketPerPort}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class OneBiomassMarketPerPortFactory
  extends SimulationLevelFactory<Markets>
{

  private final Factory<? super SimulationScope<?>, ? extends Ports> ports;
  private final String currencyCode;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends EventPublisher
  > eventPublisher;

  @Override
  protected Markets newInstance(final SimulationScope<Void> scope) {
    checkNotNull(currencyCode, "currencyCode must not be null");
    final CurrencyUnit currencyUnit = CurrencyUnit.of(currencyCode);
    final EventPublisher eventPublisher = resolve(
      this.eventPublisher,
      scope
    ).get();
    final List<BiomassMarket> markets = resolve(ports, scope)
      .get()
      .stream()
      .map(port -> {
        final String code = port.getCode();
        return new BiomassMarket(
          port,
          code,
          currencyUnit,
          new IdSequence(code),
          eventPublisher
        );
      })
      .toList();
    return new Markets(markets);
  }
}
