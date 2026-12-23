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

package uk.ac.ox.poseidon.fishing.vessels.gears;

import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import java.time.Duration;
import java.util.function.Function;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * Reads a vessel's current gear's expected duration of one fishing event.
 * POSEIDON's gear implementations keep the expectation they were built with.
 * <p>
 * The vessel must have the gear this was built with. Where its behaviour may
 * not have built it, list it among the additional components of the vessel's
 * specification.
 */
@RequiredArgsConstructor
public class ExpectedFishingEventDuration
  implements Reporter<Vessel, Object, Duration>
{

  private final @NonNull Function<? super Vessel, ? extends Gear> gear;

  /** @throws IllegalArgumentException for a fractional-second duration */
  @Override
  public Duration apply(final Vessel vessel, final Object argument) {
    return checkWholeSeconds(
      gear.apply(vessel).getExpectedFishingEventDuration()
    );
  }
}
