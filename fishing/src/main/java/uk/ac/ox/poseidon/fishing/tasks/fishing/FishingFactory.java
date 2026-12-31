/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.catches.disposition.CatchSorting;
import uk.ac.ox.poseidon.fishing.catches.disposition.DiscardMortality;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;

/**
 * A {@link TaskFactory} counterpart of {@link Fishing}, built via
 * {@link Factories#fishing}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FishingFactory extends TaskFactory<Fishing> {

  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Gear
  > gear;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Hold
  > hold;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends FuelTank
  > fuelTank;
  private final ReporterFactory<
    ? super Vessel,
    ? super Void,
    Fisheable
  > fisheable;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends CatchSorting
  > catchSorting;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends DiscardMortality
  > discardMortality;

  private final @NonNull Factory<
    ? super SimulationScope,
    ? extends Clock
  > clock;

  @Override
  protected Fishing newInstance(final AgentScope<Vessel> scope) {
    return new Fishing(
      resolve(gear, scope),
      resolve(hold, scope),
      resolve(fuelTank, scope),
      resolve(fisheable, scope).get(),
      resolve(catchSorting, scope).get(),
      resolve(discardMortality, scope).get(),
      resolve(clock, scope).get()
    );
  }
}
