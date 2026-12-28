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

import static com.google.common.collect.ImmutableMap.toImmutableMap;
import static java.util.function.Function.identity;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Ports;

/**
 * A {@link SimulationLevelFactory} for an {@link ImmutableFuelStationGrid}
 * placing each resolved {@link FuelStation} at its own port's cell. Built
 * via {@link Factories#fuelStationGrid}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FuelStationGridFactory
  extends SimulationLevelFactory<FuelStationGrid>
{

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends ModelGrid
  > modelGrid;
  private final Factory<? super SimulationScope<Void>, ? extends Ports> ports;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends List<? extends FuelStation>
  > fuelStations;

  @Override
  protected FuelStationGrid newInstance(final SimulationScope<Void> scope) {
    final ModelGrid modelGrid = resolve(this.modelGrid, scope).get();
    final Ports ports = resolve(this.ports, scope).get();
    return new ImmutableFuelStationGrid(
      modelGrid,
      resolve(fuelStations, scope)
        .get()
        .stream()
        // An ordered map: stations hash by identity, so a HashMap's order would
        // change from run to run with the same seed
        .collect(
          toImmutableMap(identity(), fuelStation -> {
            final Cell portCell = fuelStation.getPort().getCell(ports);
            modelGrid.checkIsInGrid(portCell);
            return portCell;
          })
        )
    );
  }
}
