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

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * Picks an initial destination and plans its departure using the departure
 * rule for that destination. It trusts the rule to give the departure the
 * destination calls for and the picker's eligibility to judge each
 * destination as of that departure. It uses both answers as given. A breach
 * yields a plan with the wrong departure or a destination judged at the
 * wrong moment.
 *
 * @param <D> the destination type
 */
@RequiredArgsConstructor
public class BasicTripPlanner<D extends Destination> implements
  TripPlanner<BasicTripPlan<D>> {

  private final @NonNull Supplier<
    ? extends Optional<? extends D>
  > initialDestinationSupplier;
  private final @NonNull Function<
    ? super D,
    LocalDateTime
  > departureDateTimeForDestination;

  @Getter
  private Optional<BasicTripPlan<D>> plan = Optional.empty();

  @Override
  public void planTrip() {
    plan = initialDestinationSupplier
      .get()
      .map(destination ->
        new BasicTripPlan<>(
          destination,
          departureDateTimeForDestination.apply(destination)
        )
      );
  }
}
