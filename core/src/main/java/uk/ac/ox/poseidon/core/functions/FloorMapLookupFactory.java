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

import static lombok.AccessLevel.PACKAGE;

import java.util.NavigableMap;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link FloorMapLookup}, built
 * via {@link Factories Factories.floorMapLookup(...)}. The lookup throws on a
 * key below every entry.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FloorMapLookupFactory<
  C,
  T,
  K,
  V
> extends ReporterFactory<C, T, V> {

  private final ReporterFactory<? super C, ? super T, ? extends K> key;
  private final Factory<
    ? super SimulationScope<?>,
    ? extends NavigableMap<? super K, ? extends V>
  > map;

  @Override
  protected Reporter<C, T, V> newInstance(final Scope scope) {
    return new FloorMapLookup<>(
      resolve(key, scope).get(),
      resolve(map, scope).get()
    );
  }
}
