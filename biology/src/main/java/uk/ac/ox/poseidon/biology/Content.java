/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2025, University of Oxford.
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

package uk.ac.ox.poseidon.biology;

import javax.measure.Quantity;
import javax.measure.Unit;
import javax.measure.quantity.Mass;
import uk.ac.ox.poseidon.biology.biomass.Biomass;

/**
 * Represents quantitative content; implementations are expected to be
 * immutable, and to define {@code equals}/{@code hashCode} by value, since
 * {@link uk.ac.ox.poseidon.biology.buckets.Bucket} equality is defined in terms
 * of it.
 *
 * <p>
 * Everything that moves fish around —
 * {@link uk.ac.ox.poseidon.biology.buckets.Bucket}s, holds, landings, markets —
 * is written against this interface rather than against {@link Biomass}
 * directly, so that an age- or length-structured abundance can be introduced as
 * just another {@code Content} implementation. That's deliberate: in the legacy
 * codebase biomass- and abundance-based biology were parallel hierarchies, and
 * every piece of surrounding machinery had to be written twice.
 */
public interface Content {
  /**
   * @return this content plus {@code content}
   * @throws IllegalArgumentException if {@code content} is a different kind of
   *                                  content
   */
  Content add(Content content);

  /**
   * @return this content minus {@code content}
   * @throws IllegalArgumentException if {@code content} is a different kind of
   *                                  content, or cannot be subtracted from this
   *                                  content
   */
  Content subtract(Content content);

  /** @return this content's mass, in {@code biomassUnit} */
  default double as(final Unit<Mass> biomassUnit) {
    return this.asBiomass().as(biomassUnit);
  }

  /**
   * @param proportion the fraction to take, in {@code [0, 1]}
   * @return that portion of this content, in the same kind of content
   * @throws IllegalArgumentException if {@code proportion} is outside
   *                                  {@code [0, 1]}, including {@code NaN}
   */
  Content takePortion(double proportion);

  /**
   * @param factor the finite, non-negative factor to scale by
   * @return this content scaled by {@code factor}, in a kind that can hold the
   *         exact result for any non-negative finite factor, and the same kind
   *         whatever the factor (even {@code 0} or {@code 1})
   * @throws IllegalArgumentException if {@code factor} is negative, {@code NaN}
   *                                  or infinite
   */
  Content multiply(double factor);

  /** @return whether this content has zero mass */
  boolean isEmpty();

  /** @return this content as a plain {@link Biomass} */
  Biomass asBiomass();

  /** @return this content's mass, as a {@link Quantity} */
  default Quantity<Mass> asQuantity() {
    return this.asBiomass().asQuantity();
  }

  /** @return this content's mass, in kilograms */
  default double asKg() {
    return this.asBiomass().asKg();
  }
}
