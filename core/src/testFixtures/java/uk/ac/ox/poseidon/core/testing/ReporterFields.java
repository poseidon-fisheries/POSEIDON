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
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Finds the fields of reporter classes that are not {@code final}. A reporter
 * is shared by vessels and may be shared by runs, so whatever it remembered in
 * such a field would pass from one to the other.
 */
public final class ReporterFields {

  private ReporterFields() {}

  /**
   * @param packagePrefix the package, and its subpackages, whose reporter
   *                      classes to check, test classes excepted
   * @return the names of the fields that can be reassigned, each with its class
   */
  public static List<String> reassignableFieldNames(final String packagePrefix)
    throws IOException {
    return reporterClasses(packagePrefix)
      .stream()
      .flatMap(reporterClass -> reassignableFieldNames(reporterClass).stream())
      .distinct()
      .toList();
  }

  /**
   * @param packagePrefix the package, and its subpackages, to search
   * @return the reporter classes in them, test classes excepted
   */
  public static List<Class<?>> reporterClasses(final String packagePrefix)
    throws IOException {
    return ClassPath.from(ReporterFields.class.getClassLoader())
      .getAllClasses()
      .stream()
      .filter(info -> info.getName().startsWith(packagePrefix + "."))
      .filter(info -> !info.getName().matches(".*Test(\\$.*)?"))
      .<Class<?>>map(ClassPath.ClassInfo::load)
      .filter(Reporter.class::isAssignableFrom)
      .toList();
  }

  /**
   * @param reporterClass a reporter class
   * @return the names of its own and inherited fields that can be reassigned,
   *         each with the class declaring it
   */
  public static List<String> reassignableFieldNames(
    final Class<?> reporterClass
  ) {
    return Stream.<Class<?>>iterate(
      reporterClass,
      Objects::nonNull,
      Class::getSuperclass
    )
      .flatMap(clazz -> Arrays.stream(clazz.getDeclaredFields()))
      .filter(field -> !field.isSynthetic())
      .filter(field -> !Modifier.isFinal(field.getModifiers()))
      .map(ReporterFields::nameOf)
      .toList();
  }

  private static String nameOf(final Field field) {
    return field.getDeclaringClass().getName() + "." + field.getName();
  }
}
