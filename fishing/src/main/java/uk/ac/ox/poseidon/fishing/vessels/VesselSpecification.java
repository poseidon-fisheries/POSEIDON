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

import static lombok.AccessLevel.NONE;
import static lombok.AccessLevel.PACKAGE;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import java.util.Map;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSelector;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * What a vessel of a scenario is made of: the component that is the behaviour
 * it steps and its additional components. Creation sources supply each new
 * vessel's home-port code and attribute values separately; the specification
 * receives nothing about a vessel that already exists.
 * <p>
 * A vessel is created in a fixed order: it is constructed and joins the
 * fleet, with an account; it takes its home-port code and attributes, and is
 * placed docked at that port, in a stay starting at its creation, if it is
 * modelled, or left absent otherwise;
 * its components are built, the behaviour first, then the others in the
 * order they are listed; and its first step is scheduled, at that instant.
 * <p>
 * The additional components are given as factories or as
 * {@link ComponentSelector selectors}, resolved for present and absent vessels
 * alike. Resolving a selector builds the entry matching the vessel's
 * attributes, if any, and the selection follows later attribute updates.
 * Reading it when no entry matches throws an exception naming the attribute and
 * its value.
 * <p>
 * Built via {@link Factories#vesselSpecification}.
 */
@Getter
@AllArgsConstructor(access = PACKAGE)
public class VesselSpecification {

  /** The scope each vessel's scope narrows. */
  @Getter(NONE)
  private final SimulationScope<?> scope;

  /** The fleet the vessels join. */
  private final Fleet fleet;

  /** Gives the date-time a vessel is created at. */
  @Getter(NONE)
  @NonNull
  private final Clock clock;

  /** The component that is the behaviour each vessel steps. */
  @NonNull
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Task<Vessel>
  > behaviour;

  /** Sources resolved at each vessel's creation, in the order given. */
  @NonNull
  private final ImmutableList<
    ComponentSource<? super AgentScope<Vessel>, ?>
  > additionalComponents;

  /**
   * @return the scope of {@code vessel}, under which its components are built
   */
  AgentScope<Vessel> scopeOf(final Vessel vessel) {
    return AgentScope.of(scope, vessel);
  }

  /**
   * Creates a vessel and schedules its first step, at the current instant.
   *
   * @param id           the new vessel's id
   * @param homePortCode the code of the new vessel's home port in its port
   *                     grid, or nothing if it has none; a code matching no
   *                     port leaves the vessel without a modelled home port,
   *                     and so absent
   * @param attributes   the new vessel's attributes
   * @return the vessel created
   * @throws IllegalStateException if the fleet already has a vessel with that
   *                               id, or had one that exited
   */
  public Vessel create(
    final String id,
    final Optional<String> homePortCode,
    final Map<String, ?> attributes
  ) {
    final Vessel vessel = fleet.createVessel(id, this);
    vessel.setStartingState(homePortCode, attributes, clock.now());
    vessel.initialiseComponents();
    vessel.scheduleFirstStep();
    return vessel;
  }
}
