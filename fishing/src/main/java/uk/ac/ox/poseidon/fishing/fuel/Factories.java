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

import java.util.List;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.money.MoneyFactory;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * Factories for fuel stations and the grid that locates them.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param modelGrid the grid the stations are placed on
   * @param ports the ports the stations may be placed at
   * @param fuelStations the stations to place
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link uk.ac.ox.poseidon.fishing.fuel.FuelStationGrid} over the
   *         resolved stations
   * @see FuelStationGridFactory
   */
  public static FuelStationGridFactory fuelStationGrid(
    final Factory<? super SimulationScope<Void>, ? extends ModelGrid> modelGrid,
    final Factory<? super SimulationScope<Void>, ? extends Ports> ports,
    final Factory<
      ? super SimulationScope<Void>,
      ? extends List<? extends FuelStation>
    > fuelStations
  ) {
    return new FuelStationGridFactory(modelGrid, ports, fuelStations);
  }

  /**
   * @param ports                  the ports to put a station at
   * @param pricePerLitre             gives the non-negative price per litre,
   *                                  read for each station on each sale
   * @param pumpRateInLitresPerMinute the strictly positive pump rate
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for one
   *         {@link FuelStation} per port in {@code ports}
   * @see OneFuelStationPerPortFactory
   */
  public static OneFuelStationPerPortFactory oneFuelStationPerPort(
    final Factory<? super SimulationScope<?>, ? extends Ports> ports,
    final ReporterFactory<
      ? super Void,
      ? super FuelStation,
      Money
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
   * @param ports                  the ports to put a station at
   * @param pricePerLitre             the non-negative price per litre
   * @param pumpRateInLitresPerMinute the strictly positive pump rate
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for one
   *         {@link FuelStation} per port in {@code ports}, with a fixed
   *         price per litre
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
