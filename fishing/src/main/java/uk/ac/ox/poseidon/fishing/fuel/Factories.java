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

import static uk.ac.ox.poseidon.core.events.Factories.eventPublisher;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.utils.Factories.listOf;

import org.joda.money.BigMoney;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.money.MoneyFactory;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * Factories for fuel stations and the set of fuel stations of a run.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param fuelStations the fuel stations the scenario specifies, in their
   *                     given order
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for the
   *         run's {@link FuelStations}
   * @see FuelStations
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static FuelStationsFactory fuelStations(
    final Factory<
      ? super SimulationScope<Void>,
      ? extends FuelStation
    >... fuelStations
  ) {
    return new FuelStationsFactory(listOf(fuelStations));
  }

  /**
   * @param ports                     the ports to put a station at
   * @param pricePerLitre             gives the non-negative price per litre,
   *                                  read for each station on each sale
   * @param pumpRateInLitresPerMinute the strictly positive pump rate
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for
   *         {@link FuelStations} with one {@link FuelStation} per port in
   *         {@code ports}
   * @see OneFuelStationPerPortFactory
   */
  public static OneFuelStationPerPortFactory oneFuelStationPerPort(
    final Factory<? super SimulationScope<?>, ? extends Ports> ports,
    final ReporterFactory<
      ? super Void,
      ? super FuelStation,
      BigMoney
    > pricePerLitre,
    final double pumpRateInLitresPerMinute
  ) {
    return new OneFuelStationPerPortFactory(
      ports,
      pricePerLitre,
      pumpRateInLitresPerMinute,
      eventPublisher()
    );
  }

  /**
   * @param ports                     the ports to put a station at
   * @param pricePerLitre             the non-negative price per litre
   * @param pumpRateInLitresPerMinute the strictly positive pump rate
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for
   *         {@link FuelStations} with one {@link FuelStation} per port in
   *         {@code ports}, with a fixed price per litre
   * @see OneFuelStationPerPortFactory
   */
  public static OneFuelStationPerPortFactory oneFuelStationPerPort(
    final Factory<? super SimulationScope<?>, ? extends Ports> ports,
    final MoneyFactory pricePerLitre,
    final double pumpRateInLitresPerMinute
  ) {
    return oneFuelStationPerPort(
      ports,
      constant(pricePerLitre),
      pumpRateInLitresPerMinute
    );
  }
}
