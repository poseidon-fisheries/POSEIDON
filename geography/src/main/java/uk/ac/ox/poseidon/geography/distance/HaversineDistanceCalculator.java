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

package uk.ac.ox.poseidon.geography.distance;

import static java.lang.Math.*;

import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

/**
 * A {@link CoordinateBasedDistanceCalculator} using the haversine great-circle
 * formula: accurate over any distance, at somewhat more computational cost than
 * {@link EquirectangularDistanceCalculator}. Built via
 * {@link Factories#haversineDistanceCalculator(uk.ac.ox.poseidon.core.Factory)}
 * in this package.
 */
public class HaversineDistanceCalculator
  extends CoordinateBasedDistanceCalculator
{

  /** @param modelGrid the grid this calculator measures distances over */
  public HaversineDistanceCalculator(final ModelGrid modelGrid) {
    super(modelGrid, HaversineDistanceCalculator::haversineDistanceInKm);
  }

  /** @return the great-circle distance in kilometres between two coordinates */
  public static double haversineDistanceInKm(
    final Coordinate a,
    final Coordinate b
  ) {
    final double lat1 = toRadians(a.lat);
    final double lon1 = toRadians(a.lon);
    final double lat2 = toRadians(b.lat);
    final double lon2 = toRadians(b.lon);
    final double dLat = lat2 - lat1;
    final double dLon = lon2 - lon1;
    final double h =
      sin(dLat / 2) * sin(dLat / 2) +
      cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2);
    final double c = 2 * atan2(sqrt(h), sqrt(max(0, 1 - h)));
    return EARTH_RADIUS_IN_KM * c;
  }
}
