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

package uk.ac.ox.poseidon.core.testing;

import com.google.common.reflect.ClassPath;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import uk.ac.ox.poseidon.core.Factory;

/** Finds the classes of a package. */
public final class PackageClasses {

  private PackageClasses() {}

  /**
   * @return the classes of factories under {@code packagePrefix}
   * @throws AssertionError if there are none
   */
  public static List<Class<?>> factoryClasses(final String packagePrefix)
    throws IOException {
    final List<Class<?>> factoryClasses = classes(packagePrefix)
      .stream()
      .filter(Factory.class::isAssignableFrom)
      .filter(clazz -> !clazz.isInterface())
      // Test fixtures
      .filter(clazz -> !clazz.getName().matches(".*Test(\\$.*)?"))
      .filter(
        clazz ->
          !clazz.getPackageName().equals("uk.ac.ox.poseidon.core.testing")
      )
      .toList();
    if (factoryClasses.isEmpty()) {
      throw new AssertionError("No factory class under " + packagePrefix);
    }
    return factoryClasses;
  }

  /** @return the classes under {@code packagePrefix}, nested ones included */
  public static List<Class<?>> classes(final String packagePrefix)
    throws IOException {
    return ClassPath.from(PackageClasses.class.getClassLoader())
      .getTopLevelClassesRecursive(packagePrefix)
      .stream()
      .flatMap(info -> withNestedClasses(info.load()).stream())
      .toList();
  }

  private static List<Class<?>> withNestedClasses(final Class<?> clazz) {
    final List<Class<?>> classes = new ArrayList<>(List.of(clazz));
    Arrays.stream(clazz.getDeclaredClasses()).forEach(nestedClass ->
      classes.addAll(withNestedClasses(nestedClass))
    );
    return classes;
  }
}
