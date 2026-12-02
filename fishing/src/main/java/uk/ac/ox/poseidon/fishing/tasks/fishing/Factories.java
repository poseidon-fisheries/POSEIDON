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

import uk.ac.ox.poseidon.biology.Fisheable;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.catches.disposition.CatchSorting;
import uk.ac.ox.poseidon.fishing.catches.disposition.DiscardMortality;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;
import uk.ac.ox.poseidon.regulations.Regulations;

/**
 * Factories for fishing behavior-tree tasks and their supporting event
 * accumulator.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param gear        the gear the vessel would fish with
   * @param regulations the regulations a fishing action started now, here, is
   *                    checked against
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link CheckIfFishingHereAndNowIsLegal}
   * @see CheckIfFishingHereAndNowIsLegal
   */
  public static CheckIfFishingHereAndNowIsLegalFactory checkIfFishingHereAndNowIsLegal(
    final ComponentSource<? super AgentScope<Vessel>, ? extends Gear> gear,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Regulations<? super ExtendedFishingAction>
    > regulations
  ) {
    return new CheckIfFishingHereAndNowIsLegalFactory(gear, regulations);
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link FishingEventAccumulator}
   * @see FishingEventAccumulator
   */
  public static FishingEventAccumulatorFactory fishingEventAccumulator() {
    return new FishingEventAccumulatorFactory();
  }

  /**
   * @param propertyPath the dotted path of properties to follow from the
   *                     fishing event, e.g. {@code "action.gear"} for the gear
   *                     the fishing action was made with
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for an
   *         {@link uk.ac.ox.poseidon.core.functions.ObjectProperty} of a
   *         fishing event
   * @see FishingEventPropertyFactory
   */
  public static <R> FishingEventPropertyFactory<R> fishingEventProperty(
    final String propertyPath
  ) {
    return new FishingEventPropertyFactory<>(propertyPath);
  }

  /**
   * @param gear             the gear to fish with
   * @param hold             the hold the catch goes in
   * @param fuelTank         the tank the fuel fishing burns is taken from
   * @param fisheable        the fisheable to fish from, read for the vessel
   * @param catchSorting     sorts the catch into kept catch and discards
   * @param discardMortality determines which discards die
   * @return a {@link uk.ac.ox.poseidon.fishing.tasks.TaskFactory} for a
   *         {@link Fishing} task
   * @see Fishing
   */
  public static FishingFactory fishing(
    final ComponentSource<? super AgentScope<Vessel>, ? extends Gear> gear,
    final ComponentSource<? super AgentScope<Vessel>, ? extends Hold> hold,
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends FuelTank
    > fuelTank,
    final ReporterFactory<
      ? super AgentScope<Vessel>,
      ? super Vessel,
      ? super Void,
      Fisheable
    > fisheable,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends CatchSorting
    > catchSorting,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends DiscardMortality
    > discardMortality
  ) {
    return new FishingFactory(
      gear,
      hold,
      fuelTank,
      fisheable,
      catchSorting,
      discardMortality
    );
  }
}
