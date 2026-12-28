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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.vessels.FishingTrip;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

class CellWasFishedThisTripTest {

  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    4,
    4,
    new Envelope(0, 4, 40, 44)
  );
  private static final Double2D FIRST_POINT = new Double2D(1.5, 1.5);
  private static final Double2D SECOND_POINT = new Double2D(2.5, 1.5);
  private static final Cell FIRST_CELL = new Cell(1, 1);
  private static final Cell SECOND_CELL = new Cell(2, 1);
  private static final Cell UNFISHED_CELL = new Cell(3, 3);

  private final Vessel vessel = mock(Vessel.class);
  private final CellWasFishedThisTrip cellWasFishedThisTrip =
    new CellWasFishedThisTrip();

  @Test
  void readsTheTripOfTheVesselGiven() {
    onTripWithFishingEventsAt(FIRST_POINT);
    final Vessel otherVessel = mock(Vessel.class);
    when(otherVessel.getCurrentTrip()).thenReturn(mock(FishingTrip.class));

    assertThat(cellWasFishedThisTrip.apply(vessel, FIRST_CELL)).isTrue();
    assertThat(cellWasFishedThisTrip.apply(otherVessel, FIRST_CELL)).isFalse();
  }

  @Test
  void throwsWhenTheVesselIsNotOnAFishingTrip() {
    when(vessel.getCurrentTrip()).thenReturn(mock(Trip.class));

    assertThatThrownBy(() ->
      cellWasFishedThisTrip.apply(vessel, FIRST_CELL)
    ).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void holdsForTheCellOfAFishingEventOfTheCurrentTrip() {
    onTripWithFishingEventsAt(FIRST_POINT);

    assertThat(cellWasFishedThisTrip.apply(vessel, FIRST_CELL)).isTrue();
  }

  @Test
  void doesNotHoldForACellNotFishedThisTrip() {
    onTripWithFishingEventsAt(FIRST_POINT);

    assertThat(cellWasFishedThisTrip.apply(vessel, UNFISHED_CELL)).isFalse();
  }

  @Test
  void holdsForTheCellsOfEveryFishingEventOfTheCurrentTrip() {
    onTripWithFishingEventsAt(FIRST_POINT, SECOND_POINT);

    assertThat(cellWasFishedThisTrip.apply(vessel, FIRST_CELL)).isTrue();
    assertThat(cellWasFishedThisTrip.apply(vessel, SECOND_CELL)).isTrue();
    assertThat(cellWasFishedThisTrip.apply(vessel, UNFISHED_CELL)).isFalse();
  }

  private void onTripWithFishingEventsAt(final Double2D... points) {
    final List<FishingActionEvent> fishingEvents = Stream.of(points)
      .map(CellWasFishedThisTripTest::fishingEventAt)
      .toList();
    final FishingTrip trip = mock(FishingTrip.class);
    when(trip.getFishingEvents()).thenReturn(fishingEvents);
    when(vessel.getCurrentTrip()).thenReturn(trip);
  }

  private static FishingActionEvent fishingEventAt(final Double2D point) {
    final ExtendedFishingAction action = mock(ExtendedFishingAction.class);
    when(action.getModelGrid()).thenReturn(MODEL_GRID);
    when(action.getStartPoint()).thenReturn(point);
    return new FishingActionEvent(action, null);
  }
}
