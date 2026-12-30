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

package uk.ac.ox.poseidon.fishing.fuel;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.BigMoney;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * A {@link SimulationLevelFactory} creating {@link FuelStations} with one
 * {@link FuelStation} per port in {@code ports}, all sharing the same price per
 * litre, which each station reads for itself, and the same pump rate. Built via
 * {@link Factories#oneFuelStationPerPort}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class OneFuelStationPerPortFactory
  extends SimulationLevelFactory<FuelStations>
{

  private final Factory<? super SimulationScope<Void>, ? extends Ports> ports;
  private final ReporterFactory<
    ? super Void,
    ? super FuelStation,
    BigMoney
  > pricePerLitre;
  private final double pumpRateInLitresPerMinute;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends EventPublisher
  > eventPublisher;

  @Override
  protected FuelStations newInstance(final SimulationScope<Void> scope) {
    final EventPublisher eventPublisher = resolve(
      this.eventPublisher,
      scope
    ).get();
    final Function<? super FuelStation, BigMoney> pricePerLitre =
      contextualised(scope, this.pricePerLitre);
    final List<FuelStation> fuelStations = resolve(ports, scope)
      .get()
      .stream()
      .map(port ->
        new FuelStation(
          port,
          port.getCode(),
          eventPublisher,
          pricePerLitre,
          pumpRateInLitresPerMinute
        )
      )
      .toList();
    return new FuelStations(fuelStations);
  }
}
