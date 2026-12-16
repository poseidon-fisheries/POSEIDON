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

package uk.ac.ox.poseidon.io.tables;

import static com.google.common.base.Preconditions.checkArgument;

import javax.measure.MeasurementException;
import javax.measure.Quantity;
import javax.measure.Unit;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import tech.units.indriya.format.SimpleUnitFormat;
import tech.units.indriya.unit.Units;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.utils.Measurements;

/**
 * A {@link DerivedLevelFactory} for a {@link QuantityFromRow}. Built via
 * {@link Factories#quantityFromRow}, {@link Factories#massFromRow} and
 * {@link Factories#speedFromRow}.
 *
 * @param <S> the scope
 * @param <Q> the quantity type
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class QuantityFromRowFactory<
  S extends Scope,
  Q extends Quantity<Q>
> extends DerivedLevelFactory<S, QuantityFromRow<Q>> {

  private final String columnName;
  private final String unitString;
  private final String quantityClassName;

  /**
   * The builder, begun by hand to check the unit and the quantity class when
   * they are set: {@code @SuperBuilder} fills in the rest. Whether the unit has
   * the class's dimension needs both, so it is checked when the factory builds
   * its reader. Its check for a hand-written builder constructor does not see
   * one on a generic class.
   */
  public abstract static class QuantityFromRowFactoryBuilder<
    S extends Scope,
    Q extends Quantity<Q>,
    C extends QuantityFromRowFactory<S, Q>,
    B extends QuantityFromRowFactoryBuilder<S, Q, C, B>
  > extends DerivedLevelFactory.DerivedLevelFactoryBuilder<
    S,
    QuantityFromRow<Q>,
    C,
    B
  > {

    /**
     * @throws IllegalArgumentException if the unit does not parse
     */
    public B unitString(final String unitString) {
      requireParsable(unitString);
      this.unitString = unitString;
      return self();
    }

    /**
     * @throws IllegalArgumentException if the class is not a {@link Quantity}
     */
    public B quantityClassName(final String quantityClassName) {
      quantityClass(quantityClassName);
      this.quantityClassName = quantityClassName;
      return self();
    }
  }

  /**
   * @throws IllegalArgumentException if the unit has another dimension than
   *                                  the quantity class
   */
  @Override
  protected QuantityFromRow<Q> newInstance(final S scope) {
    final Class<Q> quantityClass = quantityClass(quantityClassName);
    final Unit<Q> systemUnit = Units.getInstance().getUnit(quantityClass);
    checkArgument(
      systemUnit != null,
      "No system unit for quantity class %s",
      quantityClassName
    );
    final Unit<Q> unit = Measurements.parseUnit(
      unitString,
      quantityClass,
      systemUnit.getDimension()
    );
    checkArgument(
      unit != null,
      "Unit '%s' has the wrong dimension for %s in column '%s'",
      unitString,
      quantityClassName,
      columnName
    );
    return new QuantityFromRow<>(columnName, unit);
  }

  private static void requireParsable(final String unitString) {
    try {
      SimpleUnitFormat.getInstance().parse(unitString);
    } catch (final IllegalArgumentException | MeasurementException e) {
      throw new IllegalArgumentException(
        "Cannot parse unit '%s'".formatted(unitString),
        e
      );
    }
  }

  private static <Q extends Quantity<Q>> Class<Q> quantityClass(
    final String quantityClassName
  ) {
    final Class<?> loadedClass;
    try {
      loadedClass = Class.forName(
        quantityClassName,
        false,
        QuantityFromRowFactory.class.getClassLoader()
      );
    } catch (final ClassNotFoundException e) {
      throw new IllegalArgumentException(
        "Unknown quantity class: " + quantityClassName,
        e
      );
    }
    checkArgument(
      Quantity.class.isAssignableFrom(loadedClass),
      "Class %s does not implement Quantity",
      quantityClassName
    );
    // The configured class supplies the quantity type at runtime.
    @SuppressWarnings("unchecked")
    final Class<Q> quantityClass = (Class<Q>) loadedClass;
    return quantityClass;
  }
}
