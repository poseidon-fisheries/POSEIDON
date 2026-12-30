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

import static uk.ac.ox.poseidon.core.testing.PackageClasses.factoryClasses;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.util.List;

/** Finds the factories whose constructor any package can call. */
public final class FactoryConstructors {

  private FactoryConstructors() {}

  /**
   * @param packagePrefix the package, and its subpackages, to search
   * @return the concrete factories with a public constructor
   */
  public static List<Class<?>> factoriesWithPublicConstructors(
    final String packagePrefix
  ) throws IOException {
    return factoryClasses(packagePrefix)
      .stream()
      .filter(clazz -> !Modifier.isAbstract(clazz.getModifiers()))
      .filter(clazz -> clazz.getConstructors().length > 0)
      .toList();
  }
}
