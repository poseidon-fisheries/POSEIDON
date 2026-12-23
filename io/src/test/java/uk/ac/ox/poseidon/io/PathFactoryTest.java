/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.io.paths.Factories.path;
import static uk.ac.ox.poseidon.io.paths.Factories.workingDirectory;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.io.paths.PathFactory;

@SuppressFBWarnings("DMI")
class PathFactoryTest {

  private static final String FOLDERS = "/a/b/c/";
  private static final String FILENAME = "file.txt";

  @Test
  void newInstanceSimpleFile() {
    final PathFactory<Scope> pathFactory = path(FILENAME);
    assertThat(resolve(pathFactory, GLOBAL_SCOPE).get()).isEqualTo(
      Path.of(FILENAME)
    );
  }

  @Test
  void newInstanceFileInFolder() {
    final PathFactory<Scope> pathFactory = path(FOLDERS + FILENAME);
    assertThat(resolve(pathFactory, GLOBAL_SCOPE).get()).isEqualTo(
      Path.of(FOLDERS + FILENAME)
    );
  }

  @Test
  void anAbsolutePathIgnoresItsParent() {
    assertThat(
      resolve(path(path("/x/y"), FOLDERS + FILENAME), GLOBAL_SCOPE).get()
    ).isEqualTo(Path.of(FOLDERS + FILENAME));
  }

  @Test
  void aRelativePathStaysRelativeToTheWorkingDirectory() {
    assertThat(path(FILENAME).getParent()).isEqualTo(workingDirectory());
    assertThat(resolve(path(FILENAME), GLOBAL_SCOPE).get()).isRelative();
  }

  @Test
  void aNestedPathCanBeWrittenAsOneString() {
    assertThat(
      resolve(path(path("a"), "b/" + FILENAME), GLOBAL_SCOPE).get()
    ).isEqualTo(Path.of("a", "b", FILENAME));
  }

  @Test
  void javaPathsGiveTheSameFactoriesAsStrings() {
    assertThat(path(Path.of(FILENAME))).isEqualTo(path(FILENAME));
    assertThat(path(path(FOLDERS), Path.of(FILENAME))).isEqualTo(
      path(path(FOLDERS), FILENAME)
    );
  }

  @Test
  void newInstanceWithParent() {
    final PathFactory<Scope> pathFactory = path(path(FOLDERS), FILENAME);
    assertThat(resolve(pathFactory, GLOBAL_SCOPE).get()).isEqualTo(
      Path.of(FOLDERS + FILENAME)
    );
  }
}
