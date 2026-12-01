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

package uk.ac.ox.poseidon.fishing.trips;

import uk.ac.ox.poseidon.fishing.vessels.HasVessel;
import uk.ac.ox.poseidon.fishing.vessels.Trip;

/**
 * An event broadcast by a {@link Trip}, e.g. {@link TripStartEvent} or
 * {@link TripEndEvent}. It reports what happened, as its vessel and values
 * that are final once the trip has started or ended, rather than the trip
 * itself: only the vessel holds the trip that is under way, as its current
 * trip.
 */
public interface TripEvent extends HasVessel {}
