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

import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.badlogic.gdx.ai.btree.Task;
import com.google.common.collect.ImmutableList;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SimulationLevelFactory} counterpart of {@link VesselSpecification},
 * built via {@link Factories#vesselSpecification}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class VesselSpecificationFactory
  extends SimulationLevelFactory<VesselSpecification>
{

  private final Factory<? super SimulationScope, ? extends Fleet> fleet;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Task<Vessel>
  > behaviour;

  @Singular
  private final ImmutableList<
    ComponentSource<? super AgentScope<Vessel>, ?>
  > additionalComponents;

  private final @NonNull Factory<
    ? super SimulationScope,
    ? extends Clock
  > clock;

  @Override
  protected VesselSpecification newInstance(final SimulationScope scope) {
    return new VesselSpecification(
      scope,
      resolve(fleet, scope).get(),
      resolve(clock, scope).get(),
      checkNotNull(behaviour),
      additionalComponents
    );
  }
}
