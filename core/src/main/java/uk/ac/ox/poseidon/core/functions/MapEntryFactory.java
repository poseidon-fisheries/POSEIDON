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
import java.util.NoSuchElementException;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.utils.Literals;

/**
 * A {@link DerivedLevelFactory} that resolves a fixed key against a resolved
 * {@link Map} and returns the corresponding value, once, at resolution time —
 * unlike {@link MapLookup}/{@link MapLookupFactory}, which resolve the map
 * once but look up the key on every call. There's no separate
 * plain component class here: the produced value {@code V} is returned as-is,
 * with no wrapper type to carry documentation, so this factory carries the
 * behavior doc directly. A key with no entry throws a
 * {@link NoSuchElementException} naming the key when the factory is resolved;
 * there is no default. Built via {@link Factories#mapEntry(Factory, Object)}.
 */
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MapEntryFactory<
  S extends Scope,
  K,
  V
> extends DerivedLevelFactory<S, V> {

  private final Factory<? super S, ? extends Map<? super K, ? extends V>> map;
  private final K key;

  /**
   * The builder, begun by hand to check the key when it is set:
   * {@code @SuperBuilder} fills in the rest. Its check for a hand-written
   * builder constructor does not see one on a generic class.
   */
  public abstract static class MapEntryFactoryBuilder<
    S extends Scope,
    K,
    V,
    C extends MapEntryFactory<S, K, V>,
    B extends MapEntryFactoryBuilder<S, K, V, C, B>
  > extends DerivedLevelFactory.DerivedLevelFactoryBuilder<S, V, C, B> {

    /**
     * @throws IllegalArgumentException if the key is not a literal
     */
    public B key(final K key) {
      this.key = Literals.requireLiteral(key, "key");
      return self();
    }
  }

  @Override
  protected V newInstance(final S scope) {
    final Map<? super K, ? extends V> resolved = resolve(map, scope).get();
    final V value = resolved.get(key);
    if (value == null && !resolved.containsKey(key)) {
      throw new NoSuchElementException(
        String.format("No entry for key %s.", key)
      );
    }
    return value;
  }
}
