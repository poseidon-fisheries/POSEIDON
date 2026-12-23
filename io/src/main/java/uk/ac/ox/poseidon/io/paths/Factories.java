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

package uk.ac.ox.poseidon.io.paths;

import static uk.ac.ox.poseidon.core.utils.Factories.runId;

import java.nio.file.Path;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for filesystem {@link Path}s: paths written out in the scenario,
 * and directories known only when the program runs, such as a simulation's own.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param path the path, absolute or relative to the working directory
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for
   *         {@code path}
   * @see PathFactory
   */
  public static PathFactory<Scope> path(final String path) {
    return path(Path.of(path));
  }

  /**
   * @param path the path, absolute or relative to the working directory
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for
   *         {@code path}
   * @see PathFactory
   */
  public static PathFactory<Scope> path(final Path path) {
    return path(workingDirectory(), path);
  }

  /**
   * @param parent factory for the path to start from
   * @param path   the path relative to {@code parent}; an absolute path ignores
   *               it
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for
   *         {@code path} resolved against {@code parent}
   * @see PathFactory
   */
  public static <S extends Scope> PathFactory<S> path(
    final Factory<? super S, ? extends Path> parent,
    final String path
  ) {
    return path(parent, Path.of(path));
  }

  /**
   * @param parent factory for the path to start from
   * @param path   the path relative to {@code parent}; an absolute path ignores
   *               it
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for
   *         {@code path} resolved against {@code parent}
   * @see PathFactory
   */
  public static <S extends Scope> PathFactory<S> path(
    final Factory<? super S, ? extends Path> parent,
    final Path path
  ) {
    // Scenario files use the same separator on every platform
    return new PathFactory<>(parent, path.toString().replace("\\", "/"));
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for the
   *         directory the program runs in
   * @see WorkingDirectoryFactory
   */
  public static WorkingDirectoryFactory workingDirectory() {
    return new WorkingDirectoryFactory();
  }

  /**
   * @param parent factory for the parent directory the per-simulation
   *               subdirectory is created under
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for the
   *         resolved simulation's subdirectory
   * @see SimulationFolderFactory
   */
  public static SimulationFolderFactory simulationFolder(
    final Factory<? super SimulationScope<?>, ? extends Path> parent
  ) {
    return new SimulationFolderFactory(parent, runId());
  }
}
