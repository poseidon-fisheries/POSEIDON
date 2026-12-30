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

package uk.ac.ox.poseidon.geography.grids;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.nio.file.Path;
import java.util.function.Supplier;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Resolves {@code ncFilePath} against scope once (cheap — no file I/O), and
 * returns a {@link Supplier} whose {@code get()} opens a fresh, independent
 * {@link StaticNetCdfGridReader} on every call. See
 * {@link TimeIndexedNetCdfGridReaderFactory} for why the supplier indirection
 * matters.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class StaticNetCdfGridReaderFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  Supplier<StaticNetCdfGridReader>
> {

  private final Factory<? super S, ? extends Path> ncFilePath;
  private final String latitudeDimensionName;
  private final String longitudeDimensionName;

  @Override
  protected Supplier<StaticNetCdfGridReader> newInstance(final S scope) {
    final Path resolvedPath = resolve(ncFilePath, scope).get();
    return () ->
      new StaticNetCdfGridReader(
        resolvedPath,
        latitudeDimensionName,
        longitudeDimensionName
      );
  }
}
