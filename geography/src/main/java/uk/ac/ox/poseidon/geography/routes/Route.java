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

package uk.ac.ox.poseidon.geography.routes;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.collect.ImmutableList;
import java.util.List;
import lombok.Value;
import sim.util.Double2D;

/**
 * A route across the model grid: the points passed through in order, with
 * straight lines between them, and the length in kilometres of each part. The
 * total length is summed once when the route is created. A route of a single
 * point has no parts and zero length.
 */
@Value
public class Route {

  ImmutableList<Double2D> points;
  ImmutableList<Double> segmentLengthsInKm;
  double totalLengthInKm;

  /**
   * @param points             the points passed through in order, at least
   *                           one
   * @param segmentLengthsInKm the length in kilometres of each part between
   *                           consecutive points, non-negative and finite
   * @throws IllegalArgumentException if {@code points} is empty, if
   *                                  {@code segmentLengthsInKm} does not have
   *                                  one entry fewer than {@code points}, or if
   *                                  any segment length is negative or not
   *                                  finite
   */
  public Route(
    final List<Double2D> points,
    final List<Double> segmentLengthsInKm
  ) {
    checkNotNull(points, "points must not be null");
    checkNotNull(segmentLengthsInKm, "segmentLengthsInKm must not be null");
    checkArgument(
      !points.isEmpty(),
      "A route must contain at least one point."
    );
    checkArgument(
      segmentLengthsInKm.size() == points.size() - 1,
      "Expected %s segment lengths for %s points, but got %s.",
      points.size() - 1,
      points.size(),
      segmentLengthsInKm.size()
    );
    this.points = ImmutableList.copyOf(points);
    this.segmentLengthsInKm = ImmutableList.copyOf(segmentLengthsInKm);
    this.totalLengthInKm = this.segmentLengthsInKm
      .stream()
      .mapToDouble(segmentLengthInKm -> {
        checkArgument(
          Double.isFinite(segmentLengthInKm) && segmentLengthInKm >= 0.0,
          "Segment length must be finite and non-negative, but was %s.",
          segmentLengthInKm
        );
        return segmentLengthInKm;
      })
      .sum();
  }
}
