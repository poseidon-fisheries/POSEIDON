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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.fishing.choices.Factories.destinationCell;
import static uk.ac.ox.poseidon.fishing.choices.Factories.profitPerHour;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.events.HasDateTime;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.events.SimpleListener;
import uk.ac.ox.poseidon.fishing.trips.FishingTripEndEvent;
import uk.ac.ox.poseidon.fishing.trips.TripEndEvent;
import uk.ac.ox.poseidon.fishing.trips.TripEvent;
import uk.ac.ox.poseidon.fishing.vessels.accounts.Account;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.positions.Positions;

class TripRecordingTest {

  private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 6, 0);
  private static final Cell CELL = new Cell(1, 1);
  private final Vessel vessel = mock(Vessel.class);
  private final ModelGrid grid = mock(ModelGrid.class);
  private final Port port = testPort("P1", new Cell(0, 0).getPoint());

  private FishingTrip trip(final boolean cellDestination) {
    @SuppressWarnings("unchecked")
    final Positions<Vessel> positions = mock(Positions.class);
    when(vessel.getVesselPositions()).thenReturn(positions);
    when(positions.getModelGrid()).thenReturn(grid);
    when(vessel.getEventManager()).thenReturn(new SimpleEventManager());
    when(vessel.getAccount()).thenReturn(new Account());
    when(vessel.isDocked()).thenReturn(true);
    return new FishingTrip(vessel, port, cellDestination ? CELL : port, START);
  }

  /** @return a fishing trip's end event with {@code destinations} */
  private FishingTripEndEvent endEventWithDestinations(
    final List<Destination> destinations
  ) {
    return new FishingTripEndEvent(
      vessel,
      START.plusHours(3),
      ImmutableList.copyOf(destinations),
      ImmutableMap.of(),
      Duration.ofHours(2)
    );
  }

  /** @return the list {@code trip}'s end events will be added to */
  private static List<TripEndEvent> endEventsOf(final Trip trip) {
    final List<TripEndEvent> events = new ArrayList<>();
    trip
      .getEventManager()
      .addListener(new SimpleListener<>(TripEndEvent.class, events::add));
    return events;
  }

  private void dock(final Trip trip, final LocalDateTime time) {
    trip.getEventManager().broadcast(new DockingEvent(vessel, port, time));
  }

  @Test
  void destinationsIncludeInitialAndRepeatedAssignmentsAndCannotBeChangedByReaders() {
    final FishingTrip trip = trip(true);
    trip.setDestinationToTripOrigin();
    trip.setDestination(CELL);
    assertThat(trip.getDestinations()).containsExactly(CELL, port, CELL);
    assertThatThrownBy(() -> trip.getDestinations().clear()).isInstanceOf(
      UnsupportedOperationException.class
    );
    assertThat(
      resolve(destinationCell(), GLOBAL_SCOPE)
        .get()
        .apply(null, endEventWithDestinations(trip.getDestinations()))
    ).contains(CELL);
  }

  @Test
  void aRejectedDestinationIsNotRecorded() {
    final FishingTrip trip = trip(true);
    final Cell outside = new Cell(99, 99);
    doThrow(new IllegalArgumentException("outside"))
      .when(grid)
      .checkIsInGrid(outside.getPoint());
    assertThatThrownBy(() -> trip.setDestination(outside)).isInstanceOf(
      IllegalArgumentException.class
    );
    assertThat(trip.getDestinations()).containsExactly(CELL);
    assertThat(trip.getDestination()).isEqualTo(CELL);
  }

  @Test
  void portsGiveNoKeyAndSeveralDistinctCellsFail() {
    final FishingTrip trip = trip(false);
    assertThat(
      resolve(destinationCell(), GLOBAL_SCOPE)
        .get()
        .apply(null, endEventWithDestinations(trip.getDestinations()))
    ).isEmpty();
    trip.setDestination(CELL);
    trip.setDestination(new Cell(2, 2));
    assertThatIllegalStateException().isThrownBy(() ->
      resolve(destinationCell(), GLOBAL_SCOPE)
        .get()
        .apply(null, endEventWithDestinations(trip.getDestinations()))
    );
  }

  @Test
  void tripEventsGiveTheirVesselAndTheFishingEndGivesItsEndRatherThanArrivalTime() {
    final FishingTrip trip = trip(true);
    final List<TripEvent> events = new ArrayList<>();
    trip
      .getEventManager()
      .addListener(new SimpleListener<>(TripEvent.class, events::add));
    trip.start();
    dock(trip, START.plusHours(2));
    trip.endTrip(START.plusHours(3), List.of());
    assertThat(trip).isInstanceOf(HasVessel.class);
    assertThat(events)
      .hasSize(2)
      .allSatisfy(event -> assertThat(event.getVessel()).isSameAs(vessel));
    assertThat(((HasDateTime) events.getLast()).getDateTime()).isEqualTo(
      START.plusHours(3)
    );
    assertThat(new DockingEvent(vessel, port, START))
      .isInstanceOf(HasVessel.class)
      .extracting(DockingEvent::getVessel)
      .isSameAs(vessel);
    assertThat(new UndockingEvent(vessel, port, START))
      .isInstanceOf(HasVessel.class)
      .extracting(UndockingEvent::getVessel)
      .isSameAs(vessel);
  }

  @Test
  void profitUsesTheFinalAccountAndTimeAtSea() {
    final FishingTrip trip = trip(true);
    trip.recordRevenue(Money.of(CurrencyUnit.EUR, 120));
    final List<Double> profits = new ArrayList<>();
    trip
      .getEventManager()
      .addListener(
        new SimpleListener<>(FishingTripEndEvent.class, event ->
          profits.add(
            resolve(profitPerHour(), GLOBAL_SCOPE).get().apply(null, event)
          )
        )
      );
    dock(trip, START.plusMinutes(30));
    trip
      .getEventManager()
      .broadcast(new UndockingEvent(vessel, port, START.plusMinutes(45)));
    dock(trip, START.plusHours(2).plusMinutes(15));
    trip.endTrip(
      START.plusHours(3),
      List.of(() -> Money.of(CurrencyUnit.EUR, 20))
    );
    assertThat(profits).containsExactly(50.0);

    final TripEndEvent shortTripEnd = new TripEndEvent(
      vessel,
      START.plusHours(3),
      ImmutableList.of(CELL),
      ImmutableMap.of(CurrencyUnit.EUR, Money.of(CurrencyUnit.EUR, 100)),
      Duration.ofSeconds(36)
    );
    assertThat(
      resolve(profitPerHour(), GLOBAL_SCOPE).get().apply(null, shortTripEnd)
    ).isEqualTo(10_000.0);
  }

  @Test
  void emptyAccountGivesZeroButNoTimeAtSeaFailsEvenWithAnEmptyAccount() {
    final FishingTrip trip = trip(true);
    final List<TripEndEvent> ends = endEventsOf(trip);
    dock(trip, START.plusHours(2));
    trip.endTrip(START.plusHours(3), List.of());
    assertThat(
      resolve(profitPerHour(), GLOBAL_SCOPE).get().apply(null, ends.getFirst())
    ).isZero();
    final FishingTrip noTime = trip(true);
    final List<TripEndEvent> noTimeEnds = endEventsOf(noTime);
    dock(noTime, START);
    noTime.endTrip(START, List.of());
    assertThatIllegalStateException().isThrownBy(() ->
      resolve(profitPerHour(), GLOBAL_SCOPE)
        .get()
        .apply(null, noTimeEnds.getFirst())
    );
  }

  @Test
  void multipleCurrenciesFail() {
    final FishingTrip trip = trip(true);
    trip.recordRevenue(Money.of(CurrencyUnit.EUR, 10));
    trip.recordRevenue(Money.of(CurrencyUnit.USD, 20));
    final List<TripEndEvent> ends = endEventsOf(trip);
    dock(trip, START.plusHours(1));
    trip.endTrip(START.plusHours(2), List.of());
    assertThatIllegalStateException().isThrownBy(() ->
      resolve(profitPerHour(), GLOBAL_SCOPE).get().apply(null, ends.getFirst())
    );
  }

  @Test
  void anEndEventKeepsWhatTheTripWasAtItsEnd() {
    final FishingTrip trip = trip(true);
    trip.recordRevenue(Money.of(CurrencyUnit.EUR, 10));
    final List<TripEndEvent> ends = endEventsOf(trip);
    dock(trip, START.plusHours(1));
    trip.endTrip(START.plusHours(2), List.of());

    trip.recordRevenue(Money.of(CurrencyUnit.EUR, 5));
    trip.setDestinationToTripOrigin();

    final TripEndEvent end = ends.getFirst();
    assertThat(end.getVessel()).isSameAs(vessel);
    assertThat(end.getEndDateTime()).isEqualTo(START.plusHours(2));
    assertThat(end.getDestinations()).containsExactly(CELL);
    assertThat(end.getBalances()).containsExactly(
      entry(CurrencyUnit.EUR, Money.of(CurrencyUnit.EUR, 10))
    );
    assertThat(end.getTotalTimeAtSea()).isEqualTo(Duration.ofHours(1));
  }
}
