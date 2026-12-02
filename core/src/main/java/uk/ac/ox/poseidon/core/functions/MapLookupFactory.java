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

package uk.ac.ox.poseidon.core.functions;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.Map;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.utils.Literals;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link MapLookup}, built via
 * {@link Factories Factories.mapLookup(...)}. The lookup throws on a key with no
 * entry, unless a default value is given, which it returns instead.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MapLookupFactory<S extends Scope, C, T, K, V>
  extends DerivedLevelFactory<S, Reporter<C, T, V>>
  implements ReporterFactory<S, C, T, V>
{

  private final ReporterFactory<
    ? super S,
    ? super C,
    ? super T,
    ? extends K
  > key;
  private final Factory<? super S, ? extends Map<? super K, ? extends V>> map;

  /** The value for a key with no entry, or {@code null} to throw instead. */
  private final V defaultValue;

  /**
   * The builder, begun by hand to check the default value when it is set:
   * {@code @SuperBuilder} fills in the rest. Its check for a hand-written
   * builder constructor does not see one on a generic class.
   */
  public abstract static class MapLookupFactoryBuilder<
    S extends Scope,
    C,
    T,
    K,
    V,
    C2 extends MapLookupFactory<S, C, T, K, V>,
    B extends MapLookupFactoryBuilder<S, C, T, K, V, C2, B>
  > extends DerivedLevelFactory.DerivedLevelFactoryBuilder<
    S,
    Reporter<C, T, V>,
    C2,
    B
  > {

    /**
     * @throws IllegalArgumentException if the default value is neither
     *                                  {@code null} nor a literal
     */
    public B defaultValue(final V defaultValue) {
      this.defaultValue =
        defaultValue == null
          ? null
          : Literals.requireLiteral(defaultValue, "defaultValue");
      return self();
    }
  }

  @Override
  protected Reporter<C, T, V> newInstance(final S scope) {
    return new MapLookup<>(
      resolve(key, scope).get(),
      resolve(map, scope).get(),
      defaultValue
    );
  }
}
