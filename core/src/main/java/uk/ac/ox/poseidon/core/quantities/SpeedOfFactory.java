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

package uk.ac.ox.poseidon.core.quantities;

import javax.measure.Unit;
import javax.measure.quantity.Speed;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

/**
 * A {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for {@link Speed}
 * quantities, built via {@link Factories Factories.speedOf(...)}.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class SpeedOfFactory extends AbstractQuantityFactory<Speed> {

  /**
   * @param value      the numeric speed value
   * @param unitString the unit, in the format produced by
   *                   {@code Unit.toString()}
   */
  public SpeedOfFactory(final double value, final String unitString) {
    super(value, unitString);
  }

  /**
   * @param value the numeric speed value
   * @param unit  the unit the value is expressed in
   */
  public SpeedOfFactory(final double value, final Unit<Speed> unit) {
    super(value, unit.toString());
  }

  @Override
  protected Class<Speed> quantityClass() {
    return Speed.class;
  }
}
