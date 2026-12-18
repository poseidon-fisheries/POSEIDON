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

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import java.util.Optional;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.geography.Destination;

/**
 * A {@link TaskFactory} for a {@link TripBlock} of a {@link FishingTrip}, so that the trip records its fishing events and announces its start and end to readers of fishing trips. Built via
 * {@link Factories#fishingTrip}.
 */
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FishingTripBlockFactory
  extends AbstractTripBlockFactory<FishingTrip>
{

  /**
   * @param initialDestinationSupplier gives the trip's first destination for
   *                                   the vessel, or none if it should not
   *                                   leave
   * @param tripCosts                  give the costs of the finished trip,
   *                                   charged in order; possibly none
   * @param children                   the tasks run in sequence during the
   *                                   trip
   */
  public FishingTripBlockFactory(
    final ReporterFactory<
      ? super AgentScope<Vessel>,
      ? super Vessel,
      ? super Void,
      ? extends Optional<? extends Destination>
    > initialDestinationSupplier,
    final ImmutableList<
      ? extends ReporterFactory<
        ? super AgentScope<Vessel>,
        ? super Vessel,
        ? super FishingTrip,
        ? extends Money
      >
    > tripCosts,
    final ImmutableList<
      ? extends Factory<? super AgentScope<Vessel>, ? extends Task<Vessel>>
    > children
  ) {
    super(initialDestinationSupplier, tripCosts, children);
  }

  @Override
  TripBlock.TripConstructor<FishingTrip> tripConstructor() {
    return FishingTrip::new;
  }
}
