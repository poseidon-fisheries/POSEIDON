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

package uk.ac.ox.poseidon.fishing.regulations.actions;

import com.google.common.collect.ImmutableMap;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.Getter;
import lombok.NonNull;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.reporters.HomePort;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.regulations.ExtendedAction;

/**
 * A {@link FishingAction} with zero duration: starts and ends at the same
 * instant, at a given place, with a given {@link Gear}.
 */
@Getter
public class InstantFishingAction
  extends ExtendedAction<Vessel>
  implements TemporalFishingAction, SpatialFishingAction
{

  /** The gear the vessel is recorded as fishing with. */
  @NonNull
  private final Gear gear;

  /** The vessel's attributes when it took the action. */
  private final Map<String, Object> attributes;

  /** The vessel's home port when it took the action. */
  @NonNull
  private final Port homePort;

  /**
   * @param vessel     the vessel taking the action
   * @param dateTime   when the action happens (start and end time are the same)
   * @param coordinate where the action takes place
   * @param gear       the gear the vessel fishes with
   */
  public InstantFishingAction(
    @NonNull final Vessel vessel,
    @NonNull final LocalDateTime dateTime,
    @NonNull final Coordinate coordinate,
    @NonNull final Gear gear
  ) {
    super(vessel, dateTime, dateTime, coordinate);
    this.attributes = ImmutableMap.copyOf(vessel.getAttributes());
    this.homePort = new HomePort().apply(vessel, null);
    this.gear = gear;
  }

  /**
   * Happens at {@code dateTime}, at the vessel's current cell, with
   * {@code gear}.
   *
   * @param vessel   the vessel taking the action
   * @param dateTime when the action happens
   * @param gear     the vessel's current gear
   */
  public InstantFishingAction(
    final Vessel vessel,
    final LocalDateTime dateTime,
    final Gear gear
  ) {
    this(
      vessel,
      dateTime,
      vessel.getVesselPositions().getModelGrid().toCoordinate(vessel.getCell()),
      gear
    );
  }
}
