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

package uk.ac.ox.poseidon.io;

import java.io.IOException;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.FileUtils;
import sim.engine.SimState;
import sim.engine.Steppable;

/**
 * A {@link Steppable} that recursively deletes a directory when stepped.
 * It is the run's: each run removes its directory itself. Built via
 * {@link Factories#directoryRemover(uk.ac.ox.poseidon.core.Factory, boolean)}
 * in this package.
 */
@RequiredArgsConstructor
public class DirectoryRemover implements Steppable {

  private final System.Logger logger = System.getLogger(
    DirectoryRemover.class.getName()
  );

  private final Path directory;
  private final boolean ignoreIfAbsent;

  /**
   * @throws IllegalStateException if {@code directory} doesn't exist and
   *                               {@code ignoreIfAbsent} is {@code false}, or
   *                               if it exists but isn't a directory
   */
  @Override
  public void step(final SimState simState) {
    if (directory.toFile().exists()) {
      if (!directory.toFile().isDirectory()) {
        throw new IllegalStateException(directory + " is not a directory");
      }
      try {
        FileUtils.deleteDirectory(directory.toFile());
        logger.log(
          System.Logger.Level.INFO,
          "Deleted {0}",
          directory.toAbsolutePath()
        );
      } catch (final IOException e) {
        throw new RuntimeException(e);
      }
    } else if (!ignoreIfAbsent) {
      throw new IllegalStateException(directory + " does not exist");
    }
  }
}
