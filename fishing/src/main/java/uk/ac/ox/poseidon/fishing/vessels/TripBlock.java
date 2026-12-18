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

import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;

import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.branch.Sequence;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * A composite task that opens a trip of its kind {@code T}, runs its children
 * in sequence and closes the trip once they have all succeeded. It opens the
 * trip with the constructor it is given: a plain {@link Trip}, or a
 * {@link FishingTrip}. Only a trip block sets or clears the vessel's current
 * trip, so a behaviour that is not running has no trip open.
 *
 * <p>It has trip costs, possibly none, each a function of the finished trip of
 * its kind, which it charges as it closes the trip, before the trip's end is
 * broadcast.
 *
 * <p>When it starts running, it asks {@code initialDestinationSupplier} for the
 * trip's first destination and fails, without opening a trip, if there is
 * none. Once the trip is open, the block may not end any other way than by
 * closing it: a child that fails, or a cancellation of the block, throws, as
 * a trip left open at sea is a model error. Aborting a trip is modelled
 * inside it, by a task that heads home.
 *
 * @param <T> the kind of trip the block opens
 */
public class TripBlock<T extends Trip> extends Sequence<Vessel> {

  /** Gives a new trip, as the constructor of a trip's class does. */
  @FunctionalInterface
  interface TripConstructor<T extends Trip> {
    /**
     * @return a new trip for {@code vessel}, from {@code origin} towards
     *         {@code destination}, starting at {@code startDateTime}
     */
    T newTrip(
      Vessel vessel,
      Port origin,
      Destination destination,
      LocalDateTime startDateTime
    );
  }

  private final Supplier<
    ? extends Optional<? extends Destination>
  > initialDestinationSupplier;
  private final Clock clock;
  private final TripConstructor<T> tripConstructor;
  private final List<? extends Function<? super T, ? extends Money>> tripCosts;

  /** The trip this block opened and has not yet closed, if any. */
  private T trip;

  /**
   * @param initialDestinationSupplier gives the trip's first destination for
   *                                   the vessel, contextualised for it, or
   *                                   none if it should not leave
   * @param clock                      dates the trip's start and end
   * @param tripConstructor            opens the block's kind of trip
   * @param tripCosts                  the costs of the finished trip, charged
   *                                   in order; possibly none
   * @param children                   the tasks run in sequence during the
   *                                   trip
   * @throws IllegalArgumentException if {@code children} is empty
   */
  TripBlock(
    final Supplier<
      ? extends Optional<? extends Destination>
    > initialDestinationSupplier,
    final Clock clock,
    final TripConstructor<T> tripConstructor,
    final List<? extends Function<? super T, ? extends Money>> tripCosts,
    final List<? extends Task<Vessel>> children
  ) {
    checkArgument(!children.isEmpty(), "A trip needs at least one task.");
    this.initialDestinationSupplier = initialDestinationSupplier;
    this.clock = clock;
    this.tripConstructor = tripConstructor;
    this.tripCosts = List.copyOf(tripCosts);
    children.forEach(this::addChild);
  }

  @Override
  public void start() {
    super.start();
    trip = null;
  }

  /**
   * Opens the trip on the block's first run, or fails if there is no
   * destination, then runs the current child.
   */
  @Override
  public void run() {
    if (trip == null) {
      initialDestinationSupplier
        .get()
        .ifPresentOrElse(this::openTrip, this::fail);
    }
    if (trip != null) {
      super.run();
    }
  }

  private void openTrip(final Destination destination) {
    final Vessel vessel = getVessel();
    final LocalDateTime startDateTime = clock.now();
    vessel.startTrip(origin -> {
      final T newTrip = tripConstructor.newTrip(
        vessel,
        origin,
        destination,
        startDateTime
      );
      trip = newTrip;
      return newTrip;
    });
  }

  /**
   * Closes the trip, charging its cost, if the block succeeded.
   *
   * @throws IllegalStateException if the block failed or was cancelled with
   *                               its trip open
   */
  @Override
  public void end() {
    if (trip != null) {
      checkState(
        getStatus() == SUCCEEDED,
        "A trip block ended as %s with its trip open: a trip ends only " +
          "docked in port.",
        getStatus()
      );
      final T openTrip = trip;
      getVessel().endTrip(
        openTrip,
        clock.now(),
        tripCosts
          .stream()
          .<Supplier<Money>>map(tripCost -> () -> tripCost.apply(openTrip))
          .toList()
      );
      trip = null;
    }
  }

  private Vessel getVessel() {
    final Vessel vessel = getObject();
    checkState(vessel != null, "%s read its vessel outside a step.", this);
    return vessel;
  }
}
