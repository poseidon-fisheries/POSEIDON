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

import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import java.time.LocalDateTime;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * An {@link AgentLevelFactory} counterpart of {@link BasicTripPlanner}, built
 * via {@link Factories#basicTripPlanner(ReporterFactory, ReporterFactory)}.
 *
 * @param <A> the agent type
 * @param <D> the destination type
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class BasicTripPlannerFactory<
  A,
  D extends Destination
> extends AgentLevelFactory<A, BasicTripPlanner<D>> {

  private final @NonNull ReporterFactory<
    ? super AgentScope<A>,
    ? super A,
    ? super Void,
    ? extends Optional<? extends D>
  > initialDestinationSupplier;
  private final @NonNull ReporterFactory<
    ? super AgentScope<A>,
    ? super A,
    ? super D,
    LocalDateTime
  > departureDateTimeForDestination;

  @Override
  protected BasicTripPlanner<D> newInstance(final AgentScope<A> scope) {
    return new BasicTripPlanner<>(
      toSupplier(contextualised(scope, initialDestinationSupplier)),
      contextualised(scope, departureDateTimeForDestination)
    );
  }
}
