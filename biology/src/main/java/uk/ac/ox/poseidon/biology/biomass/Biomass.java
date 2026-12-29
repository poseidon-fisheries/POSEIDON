/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

package uk.ac.ox.poseidon.biology.biomass;

import static com.google.common.base.Preconditions.checkArgument;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkUnitRange;

import javax.measure.Quantity;
import javax.measure.Unit;
import javax.measure.quantity.Mass;
import lombok.EqualsAndHashCode;
import tech.units.indriya.quantity.Quantities;
import uk.ac.ox.poseidon.biology.Content;

/**
 * A single quantity of fish mass, immutable, finite and always non-negative.
 */
@EqualsAndHashCode
public class Biomass implements Content {

  public static final Biomass ZERO = new Biomass(0);

  private static double checkFiniteNonNegative(
    final double value,
    final String name
  ) {
    checkArgument(
      Double.isFinite(value) && value >= 0,
      "%s must be finite and non-negative but was %s",
      name,
      value
    );
    return value;
  }

  // Biomass stored internally in kilograms
  private final double biomassInKg;

  /**
   * @param biomassInKg the mass, in kilograms; must be finite and non-negative
   */
  public Biomass(final double biomassInKg) {
    this.biomassInKg = checkFiniteNonNegative(biomassInKg, "Biomass");
  }

  /**
   * @param value the mass, in {@code unit}; must convert to a non-negative
   *              number of kilograms
   * @param unit  the unit {@code value} is expressed in
   */
  public Biomass(final Number value, final Unit<Mass> unit) {
    this(
      Quantities.getQuantity(value, unit).to(KILOGRAM).getValue().doubleValue()
    );
  }

  /**
   * @param value the mass, in kilograms; must be non-negative
   * @return a new {@link Biomass} of {@code value} kilograms
   */
  public static Biomass ofKg(final double value) {
    return new Biomass(value);
  }

  @Override
  public double as(final Unit<Mass> biomassUnit) {
    return this.asQuantity().to(biomassUnit).getValue().doubleValue();
  }

  @Override
  public Biomass add(final Content content) {
    if (!(content instanceof final Biomass otherBiomass)) {
      throw new IllegalArgumentException(
        "Cannot add %s to %s".formatted(
          content.getClass().getSimpleName(),
          getClass().getSimpleName()
        )
      );
    }
    return add(otherBiomass);
  }

  /**
   * @return the sum of this and {@code content}
   */
  public Biomass add(final Biomass content) {
    return new Biomass(this.biomassInKg + content.biomassInKg);
  }

  @Override
  public Biomass subtract(final Content content) {
    if (!(content instanceof final Biomass otherBiomass)) {
      throw new IllegalArgumentException(
        "Cannot subtract %s from %s".formatted(
          content.getClass().getSimpleName(),
          getClass().getSimpleName()
        )
      );
    }
    return subtract(otherBiomass);
  }

  /**
   * @param content the amount to subtract; must not exceed this biomass
   * @return this minus {@code content}
   */
  public Biomass subtract(final Biomass content) {
    final double remainingBiomassInKg = this.biomassInKg - content.biomassInKg;
    if (remainingBiomassInKg < 0) {
      throw new IllegalArgumentException(
        "Cannot subtract %s kg from %s kg held".formatted(
          content.biomassInKg,
          this.biomassInKg
        )
      );
    }
    return new Biomass(remainingBiomassInKg);
  }

  @Override
  public Biomass takePortion(final double proportion) {
    checkUnitRange(proportion, "proportion");
    return new Biomass(this.biomassInKg * proportion);
  }

  @Override
  public Biomass multiply(final double factor) {
    checkFiniteNonNegative(factor, "factor");
    return new Biomass(this.biomassInKg * factor);
  }

  public boolean isEmpty() {
    return this.biomassInKg == 0;
  }

  @Override
  public Biomass asBiomass() {
    return this;
  }

  @Override
  public Quantity<Mass> asQuantity() {
    return Quantities.getQuantity(this.biomassInKg, KILOGRAM);
  }

  @Override
  public String toString() {
    return "Biomass(" + this.asQuantity() + ")";
  }

  @Override
  public double asKg() {
    return this.biomassInKg;
  }
}
