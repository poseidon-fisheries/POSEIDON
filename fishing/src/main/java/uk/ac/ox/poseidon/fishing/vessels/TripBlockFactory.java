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
import static uk.ac.ox.poseidon.core.functions.VoidContextConversions.toFunction;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * A {@link TaskFactory} for a {@link TripBlock}. Built via
 * {@link Factories#trip}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TripBlockFactory extends TaskFactory<TripBlock> {

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Vessel,
    ? super Void,
    ? extends Optional<? extends Destination>
  > initialDestination;

  /** Give the costs of the finished trip, charged in order; possibly none. */
  @Singular
  private final ImmutableList<
    ? extends ReporterFactory<
      ? super AgentScope<Vessel>,
      ? super Void,
      ? super Trip,
      ? extends Money
    >
  > tripCosts;

  @Singular
  private final ImmutableList<
    ? extends Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>>
  > children;

  @Override
  protected TripBlock newInstance(final AgentScope<Vessel> scope) {
    return newTripBlock(
      toSupplier(contextualised(scope, initialDestination)),
      resolve(clock(), scope).get(),
      tripCosts
        .stream()
        .<Function<? super Trip, ? extends Money>>map(tripCost ->
          toFunction(resolve(tripCost, scope).get())
        )
        .collect(toImmutableList()),
      children
        .stream()
        .<Task<Vessel>>map(child -> resolve(child, scope).get())
        .collect(toImmutableList())
    );
  }

  /**
   * @return a block of this factory's kind, over the resolved parts
   * @see TripBlock#TripBlock
   */
  TripBlock newTripBlock(
    final Supplier<
      ? extends Optional<? extends Destination>
    > initialDestination,
    final Clock clock,
    final List<? extends Function<? super Trip, ? extends Money>> tripCosts,
    final List<? extends Task<Vessel>> children
  ) {
    return new TripBlock(initialDestination, clock, tripCosts, children);
  }
}
