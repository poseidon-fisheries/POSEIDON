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

/**
 * The {@link uk.ac.ox.poseidon.fishing.trips.TripEvent}s a
 * {@link uk.ac.ox.poseidon.fishing.vessels.Trip} broadcasts. Trips are opened
 * and closed only by a {@link uk.ac.ox.poseidon.fishing.vessels.TripBlock}, so
 * {@code Trip} lives with it in the vessels package;
 * {@link uk.ac.ox.poseidon.fishing.trips.Factories}
 * builds predicates about a vessel's trips, such as
 * {@link uk.ac.ox.poseidon.fishing.trips.CellWasFishedThisTrip}.
 *
 * <p>A {@link uk.ac.ox.poseidon.fishing.trips.TripPlanner} holds a
 * {@link uk.ac.ox.poseidon.fishing.trips.TripPlan}, an initial destination
 * and a departure date-time decided together before the vessel leaves;
 * {@link uk.ac.ox.poseidon.fishing.trips.PlannedInitialDestination} and
 * {@link uk.ac.ox.poseidon.fishing.trips.PlannedDepartureDateTime} read it.
 */
package uk.ac.ox.poseidon.fishing.trips;
