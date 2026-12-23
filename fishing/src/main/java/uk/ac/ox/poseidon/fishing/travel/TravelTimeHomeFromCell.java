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

package uk.ac.ox.poseidon.fishing.travel;

import java.time.Duration;
import java.util.function.Function;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.geography.distance.DistanceCalculator;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.paths.PathLengthCalculator;

/**
 * How long a vessel takes to travel from a cell to its home port, at its
 * cruising speed. The vessel's home port and cruising speed are read at each
 * call.
 * <p>
 * The vessel must have the engine this was built with. Where its behaviour may
 * not have built it, list it among the additional components of the vessel's
 * specification.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class TravelTimeHomeFromCell
  implements Reporter<Vessel, Cell, Duration>
{

  private final @NonNull Function<? super Vessel, ? extends Engine> engine;
  private final @NonNull PathLengthCalculator pathLengthCalculator;

  /**
   * @param vessel the vessel that would travel
   * @param cell   the cell travelled from
   * @return the time to travel from {@code cell} to the vessel's home port
   * @throws IllegalStateException    if the vessel has no modelled home port
   * @throws IllegalArgumentException if there is no path
   */
  @Override
  public Duration apply(final Vessel vessel, final Cell cell) {
    final Cell homePortCell = vessel
      .getHomePortCell()
      .orElseThrow(() ->
        new IllegalStateException(
          "Vessel %s has no modelled home port.".formatted(vessel.getId())
        )
      );
    return DistanceCalculator.travelDuration(
      pathLengthCalculator.lengthInKm(cell, homePortCell),
      engine.apply(vessel).getCruisingSpeedInKph()
    );
  }
}
