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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import java.util.function.Function;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.trips.LastFishingTripStart;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * Holds when a vessel has started a fishing trip on the current calendar date.
 * It reads the vessel's {@link LastFishingTripStart}, so it never holds for a
 * vessel that has started no fishing trip.
 * <p>
 * The vessel must have the last fishing trip start this was built with. List it
 * among the additional components of the vessel's specification: nothing else
 * builds it, and it must be there before the vessel's first trip.
 */
@RequiredArgsConstructor
public class HasStartedFishingTripToday
  implements Reporter<Vessel, Object, Boolean>
{

  private final @NonNull Function<
    ? super Vessel,
    ? extends LastFishingTripStart
  > lastFishingTripStart;
  private final @NonNull Clock clock;

  @Override
  public Boolean apply(final Vessel vessel, final Object argument) {
    return lastFishingTripStart
      .apply(vessel)
      .getDate()
      .filter(date -> date.equals(clock.now().toLocalDate()))
      .isPresent();
  }
}
