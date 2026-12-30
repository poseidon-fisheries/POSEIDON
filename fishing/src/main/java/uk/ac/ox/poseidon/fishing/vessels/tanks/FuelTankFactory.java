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

package uk.ac.ox.poseidon.fishing.vessels.tanks;

import static com.google.common.base.Preconditions.checkNotNull;
import static lombok.AccessLevel.PACKAGE;
import static tech.units.indriya.unit.Units.LITRE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import javax.measure.Quantity;
import javax.measure.quantity.Volume;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * A {@link AgentLevelFactory} counterpart of {@link SimpleFuelTank}, built via
 * {@link Factories
 * Factories.fuelTank(...)/Factories.fullFuelTank(...)/
 * Factories.emptyFuelTank(...)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FuelTankFactory extends AgentLevelFactory<Vessel, FuelTank> {

  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Quantity<Volume>
  > capacity;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Quantity<Volume>
  > currentFuel;

  @Override
  protected FuelTank newInstance(final AgentScope<Vessel> scope) {
    final double capacityInLitres = resolve(
      checkNotNull(capacity, "capacity must not be null"),
      scope
    )
      .get()
      .to(LITRE)
      .getValue()
      .doubleValue();
    final double currentFuelInLitres = resolve(
      checkNotNull(currentFuel, "currentFuel must not be null"),
      scope
    )
      .get()
      .to(LITRE)
      .getValue()
      .doubleValue();
    return new SimpleFuelTank(capacityInLitres, currentFuelInLitres);
  }
}
