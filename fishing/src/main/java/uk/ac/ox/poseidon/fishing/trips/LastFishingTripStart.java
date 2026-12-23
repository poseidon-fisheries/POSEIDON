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

package uk.ac.ox.poseidon.fishing.trips;

import java.time.LocalDate;
import java.util.Optional;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A vessel's record of when its last fishing trip started. It listens to the
 * vessel's fishing trip starts from when it is built, so a trip started before
 * then is missing from it: list it among the additional components of the
 * vessel's specification, which are built when the vessel is created. A trip
 * that is not a fishing trip, such as a plain trip home, does not count.
 */
public class LastFishingTripStart implements Listener<FishingTripStartEvent> {

  // Null until a fishing trip starts
  private LocalDate date;

  /**
   * @return the date the vessel's last fishing trip started, or nothing if it
   *         has started none
   */
  public Optional<LocalDate> getDate() {
    return Optional.ofNullable(date);
  }

  @Override
  public Class<FishingTripStartEvent> getEventClass() {
    return FishingTripStartEvent.class;
  }

  @Override
  public void receive(final FishingTripStartEvent event) {
    date = event.getStartDateTime().toLocalDate();
  }
}
