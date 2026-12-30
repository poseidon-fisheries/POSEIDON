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

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableMap;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import tech.tablesaw.api.Row;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} that builds an {@link ImmutableMap} from a
 * resolved {@code tablesaw} {@link Table}: each row's key and value are
 * computed by resolved row-to-value {@link Function}s. There's no separate
 * plain component class here: the produced map is returned as-is, with no
 * wrapper type to carry documentation, so this factory carries the behavior doc
 * directly. Built via {@link Factories#mapFromTable(Factory, Factory, Factory)}
 * in this package.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MapFromTableFactory<
  S extends Scope,
  K,
  V
> extends DerivedLevelFactory<S, ImmutableMap<K, V>> {

  private final Factory<? super S, Table> table;

  private final Factory<
    ? super S,
    ? extends Function<? super Row, ? extends K>
  > keyBuilder;

  private final Factory<
    ? super S,
    ? extends Function<? super Row, ? extends V>
  > valueBuilder;

  @Override
  protected ImmutableMap<K, V> newInstance(final S scope) {
    final var keyBuilder = resolve(this.keyBuilder, scope).get();
    final var valueBuilder = resolve(this.valueBuilder, scope).get();
    final var table = resolve(this.table, scope).get();
    final int rowCount = table.rowCount();
    final var builder = ImmutableMap.<K, V>builderWithExpectedSize(rowCount);

    for (int r = 0; r < rowCount; r++) {
      final Row row = table.row(r);
      builder.put(keyBuilder.apply(row), valueBuilder.apply(row));
    }

    return builder.build();
  }
}
