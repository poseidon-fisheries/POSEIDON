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

package uk.ac.ox.poseidon.geography.grids;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.io.File;
import java.nio.file.Path;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} for a {@link ModelGrid} whose width, height,
 * and envelope are read straight from a raster grid file's own metadata (via
 * {@link CoverageWrapper}), rather than specified by hand — keeping the grid
 * aligned with a bathymetry/elevation source file without duplicating its
 * dimensions. Built via {@link Factories#modelGridFromGridFile(Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ModelGridFromGridFileFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  ModelGrid
> {

  private final Factory<? super S, ? extends Path> gridFilePath;

  @Override
  protected ModelGrid newInstance(final S scope) {
    final File gridFile = resolve(gridFilePath, scope).get().toFile();
    final CoverageWrapper coverageWrapper = new CoverageWrapper(gridFile);
    return ModelGrid.create(
      coverageWrapper.getGridWidth(),
      coverageWrapper.getGridHeight(),
      coverageWrapper.makeEnvelope()
    );
  }
}
