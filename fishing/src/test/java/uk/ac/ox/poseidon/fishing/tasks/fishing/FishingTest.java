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

package uk.ac.ox.poseidon.fishing.tasks.fishing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static uk.ac.ox.poseidon.fishing.vessels.GivenComponents.componentGiving;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.fishing.catches.disposition.CatchSorting;
import uk.ac.ox.poseidon.fishing.catches.disposition.DiscardMortality;
import uk.ac.ox.poseidon.fishing.catches.disposition.Disposition;
import uk.ac.ox.poseidon.fishing.catches.disposition.UniformDiscardMortality;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponent;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;

class FishingTest {

  private final Species a = new Species("A", null, "A");

  @Test
  void completeAppliesMortalityAfterSortingAndRecordsEveryPart()
    throws Exception {
    final Vessel vessel = mock(Vessel.class);
    final Gear gear = mock(Gear.class);
    final Hold hold = mock(Hold.class);
    final CatchSorting catchSorting = mock(CatchSorting.class);
    final Fisheable fisheable = mock(Fisheable.class);
    final Trip trip = mock(Trip.class);
    final EventManager eventManager = mock(EventManager.class);

    final Bucket grossCatch = Bucket.of(a, Biomass.ofKg(10.0));
    final Bucket retained = Bucket.of(a, Biomass.ofKg(7.0));
    final Bucket discardedAlive = Bucket.of(a, Biomass.ofKg(1.5));
    final Disposition disposition = new Disposition(
      retained,
      discardedAlive,
      Bucket.of(a, Biomass.ofKg(1.5))
    );

    when(gear.fish(fisheable)).thenReturn(grossCatch);
    when(hold.getAvailableCapacityInKg()).thenReturn(42.0);
    when(catchSorting.keep(grossCatch, 42.0)).thenReturn(retained);
    when(trip.getEventManager()).thenReturn(eventManager);

    final ExtendedFishingAction action = mock(ExtendedFishingAction.class);
    final ExposedFishing fishing = new ExposedFishing(
      componentGiving(vessel, gear),
      componentGiving(vessel, hold),
      componentGiving(vessel, mock(FuelTank.class)),
      (v, _) -> fisheable,
      catchSorting,
      (discards, fishingAction) -> {
        assertThat(fishingAction).isSameAs(action);
        assertThat(discards.getKg(a)).isEqualTo(3.0);
        return Bucket.of(a, 1.5);
      }
    );
    setTaskObject(fishing, vessel);
    setField(
      fishing,
      "trip",
      trip,
      fishing.getClass().getSuperclass().getSuperclass()
    );
    setField(fishing, "action", action, fishing.getClass().getSuperclass());

    final Task.Status status = fishing.invokeComplete();

    assertThat(status).isEqualTo(Task.Status.SUCCEEDED);
    verify(catchSorting).keep(grossCatch, 42.0);
    verify(hold).addContent(retained);
    verify(fisheable).release(discardedAlive);

    final ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(
      Object.class
    );
    verify(eventManager).broadcast(eventCaptor.capture());
    assertThat(eventCaptor.getValue()).isInstanceOf(FishingActionEvent.class);
    final FishingActionEvent event =
      (FishingActionEvent) eventCaptor.getValue();
    assertThat(event.getOutcome().getGrossCatch()).isEqualTo(grossCatch);
    assertThat(event.getOutcome().getDisposition()).isEqualTo(disposition);
  }

  @Test
  void completeWorksForEmptyCatchAndEmptyDisposition() throws Exception {
    final Vessel vessel = mock(Vessel.class);
    final Gear gear = mock(Gear.class);
    final Hold hold = mock(Hold.class);
    final CatchSorting catchSorting = mock(CatchSorting.class);
    final Fisheable fisheable = mock(Fisheable.class);
    final Trip trip = mock(Trip.class);
    final EventManager eventManager = mock(EventManager.class);

    final Bucket grossCatch = Bucket.empty();

    when(gear.fish(fisheable)).thenReturn(grossCatch);
    when(hold.getAvailableCapacityInKg()).thenReturn(0.0);
    when(catchSorting.keep(grossCatch, 0.0)).thenReturn(Bucket.empty());
    when(trip.getEventManager()).thenReturn(eventManager);

    final ExposedFishing fishing = new ExposedFishing(
      componentGiving(vessel, gear),
      componentGiving(vessel, hold),
      componentGiving(vessel, mock(FuelTank.class)),
      (v, _) -> fisheable,
      catchSorting,
      new UniformDiscardMortality(0.5)
    );
    setTaskObject(fishing, vessel);
    setField(
      fishing,
      "trip",
      trip,
      fishing.getClass().getSuperclass().getSuperclass()
    );
    setField(
      fishing,
      "action",
      mock(ExtendedFishingAction.class),
      fishing.getClass().getSuperclass()
    );

    final Task.Status status = fishing.invokeComplete();

    assertThat(status).isEqualTo(Task.Status.SUCCEEDED);
    verify(catchSorting).keep(grossCatch, 0.0);
    verify(hold).addContent(Bucket.empty());
    verify(fisheable).release(Bucket.empty());
    verify(eventManager).broadcast(any(FishingActionEvent.class));
  }

  @Test
  void startingOutsideAFishingTripThrows() throws Exception {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getCurrentTrip()).thenReturn(mock(Trip.class));
    final ExposedFishing fishing = new ExposedFishing(
      componentGiving(vessel, mock(Gear.class)),
      componentGiving(vessel, mock(Hold.class)),
      componentGiving(vessel, mock(FuelTank.class)),
      (v, _) -> mock(Fisheable.class),
      mock(CatchSorting.class),
      new UniformDiscardMortality(0.5)
    );
    setTaskObject(fishing, vessel);

    assertThatThrownBy(fishing::start)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("not on a fishing trip");
  }

  private static final class ExposedFishing extends Fishing {

    private ExposedFishing(
      final VesselComponent<Gear> gear,
      final VesselComponent<Hold> hold,
      final VesselComponent<FuelTank> fuelTank,
      final Reporter<? super Vessel, ? super Void, Fisheable> fisheable,
      final CatchSorting catchSorting,
      final DiscardMortality discardMortality
    ) {
      super(
        gear,
        hold,
        fuelTank,
        fisheable,
        catchSorting,
        discardMortality,
        () -> LocalDateTime.of(2026, 1, 1, 0, 0)
      );
    }

    private Task.Status invokeComplete() {
      return complete();
    }
  }

  private static void setField(
    final Object target,
    final String fieldName,
    final Object value,
    final Class<?> declaringClass
  ) throws Exception {
    final Field field = declaringClass.getDeclaredField(fieldName);
    field.setAccessible(true);
    field.set(target, value);
  }

  private static void setTaskObject(final Task<?> task, final Object object)
    throws Exception {
    final BehaviorTree<Object> behaviorTree = new BehaviorTree<>();
    behaviorTree.setObject(object);
    final Field treeField = Task.class.getDeclaredField("tree");
    treeField.setAccessible(true);
    treeField.set(task, behaviorTree);
  }
}
