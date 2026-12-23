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

package uk.ac.ox.poseidon.io;

import java.nio.file.Path;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for filesystem side-effects performed during a simulation run, such
 * as clearing out a target directory.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param target         factory for the directory to delete
   * @param ignoreIfAbsent whether a missing target is silently ignored rather
   *                       than an error
   * @return a {@link uk.ac.ox.poseidon.core.SimulationLevelFactory} for a
   *         {@link DirectoryRemover} over the resolved target
   * @see DirectoryRemover
   */
  public static DirectoryRemoverFactory directoryRemover(
    final Factory<? super SimulationScope<Void>, ? extends Path> target,
    final boolean ignoreIfAbsent
  ) {
    return new DirectoryRemoverFactory(target, ignoreIfAbsent);
  }
}
