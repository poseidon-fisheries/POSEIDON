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

package uk.ac.ox.poseidon.fishing.vessels;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.utils.Array;
import com.google.common.collect.ImmutableList;
import java.util.function.Function;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.tasks.branches.BranchTaskFactory;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * The parts shared by the {@link BranchTaskFactory factories} of a
 * {@link TripBlock} of each kind of trip, {@link MakeTripFactory} and
 * {@link MakeFishingTripFactory}, which differ only in the trip they open.
 *
 * @param <T> the kind of trip the block opens
 */
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public abstract class AbstractTripBlockFactory<T extends Trip> extends BranchTaskFactory {

  private final ReporterFactory<
    ? super Vessel,
    ? super Void,
    ? extends Destination
  > initialDestinationSupplier;

  /** Give the costs of the finished trip, charged in order; possibly none. */
  @Singular
  private final ImmutableList<
    ? extends ReporterFactory<? super Vessel, ? super T, ? extends Money>
  > tripCosts;

  private final @NonNull Factory<
    ? super SimulationScope,
    ? extends Clock
  > clock;

  @Override
  protected TripBlock<T> newTask(
    final AgentScope<Vessel> scope,
    final Array<Task<Vessel>> childTasks
  ) {
    return new TripBlock<>(
      toSupplier(contextualised(scope, initialDestinationSupplier)),
      resolve(clock, scope).get(),
      tripConstructor(),
      tripCosts
        .stream()
        .<Function<? super T, ? extends Money>>map(tripCost ->
          contextualised(scope, tripCost)
        )
        .collect(toImmutableList()),
      ImmutableList.copyOf(childTasks)
    );
  }

  /** @return the constructor of the kind of trip this factory's blocks open */
  abstract TripBlock.TripConstructor<T> tripConstructor();
}
