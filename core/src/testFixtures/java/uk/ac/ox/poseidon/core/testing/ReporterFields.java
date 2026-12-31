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
import com.google.common.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import uk.ac.ox.poseidon.core.Reporter;

/**
 * Checks for reporter fields that can be reassigned or hold reporters
 * asked with no input. A reporter is shared by vessels and may be shared
 * by runs, so whatever it remembered in a reassignable field would pass
 * from one to the other.
 */
public final class ReporterFields {

  private static final TypeVariable<?> REPORTER_INPUT_TYPE_PARAMETER =
    Reporter.class.getTypeParameters()[1];
  private static final TypeVariable<?> LIST_ELEMENT_TYPE_PARAMETER =
    List.class.getTypeParameters()[0];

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
    return memberVariablesInTypeHierarchy(TypeToken.of(reporterClass))
      .filter(field -> !Modifier.isFinal(field.getModifiers()))
      .map(ReporterFields::nameOf)
      .toList();
  }

  /**
   * Finds fields holding reporters asked with no input in the classes that
   * declare {@code Object} as their own input type. See
   * {@link #memberNamesHoldingReportersTakingNoInput(Class)} for the scope.
   *
   * @param packagePrefix the package and subpackages to check
   * @return each offending reporter class and field
   */
  public static List<String> memberNamesHoldingReportersTakingNoInput(
    final String packagePrefix
  ) throws IOException {
    return reporterClasses(packagePrefix)
      .stream()
      .flatMap(reporterClass ->
        memberNamesHoldingReportersTakingNoInput(reporterClass).stream()
      )
      .toList();
  }

  /**
   * For a reporter declaring {@code Object} as its input type, checks its
   * own and inherited fields for reporters accepting {@code Void} or
   * {@code ? super Void}, directly or in a list or array. The enclosing
   * reporter's input is needed in either case where a held reporter is
   * asked with no input: to test it against the answer or to use it as
   * that reporter's context.
   * <p>
   * The check misses reporters written as lambdas, reporters that pass
   * input to only some operands, and calls that give {@code null} to a
   * held reporter whose declared type accepts an input.
   *
   * @param reporterClass a reporter class
   * @return each offending reporter class and field
   */
  public static List<String> memberNamesHoldingReportersTakingNoInput(
    final Class<?> reporterClass
  ) {
    final TypeToken<?> reporterType = TypeToken.of(reporterClass);
    final boolean declaresObjectInput = reporterType
      .resolveType(REPORTER_INPUT_TYPE_PARAMETER)
      .getType()
      .equals(Object.class);
    return declaresObjectInput
      ? memberVariablesInTypeHierarchy(reporterType)
          .filter(memberVariable ->
            holdsReporterTakingNoInput(
              reporterType.resolveType(memberVariable.getGenericType())
            )
          )
          .map(
            memberVariable ->
              reporterClass.getName() + ": " + nameOf(memberVariable)
          )
          .toList()
      : List.of();
  }

  private static boolean holdsReporterTakingNoInput(
    final TypeToken<?> memberVariableType
  ) {
    final TypeToken<?> arrayComponentType =
      memberVariableType.getComponentType();
    final TypeToken<?> candidateReporterType;
    if (arrayComponentType != null) {
      candidateReporterType = arrayComponentType;
    } else if (memberVariableType.isSubtypeOf(List.class)) {
      candidateReporterType = memberVariableType.resolveType(
        LIST_ELEMENT_TYPE_PARAMETER
      );
    } else {
      candidateReporterType = memberVariableType;
    }
    return (
      candidateReporterType.isSubtypeOf(Reporter.class) &&
      isNoInputType(
        candidateReporterType
          .resolveType(REPORTER_INPUT_TYPE_PARAMETER)
          .getType()
      )
    );
  }

  private static boolean isNoInputType(final Type inputType) {
    return (
      inputType.equals(Void.class) ||
      (inputType instanceof final WildcardType wildcard &&
        Arrays.asList(wildcard.getLowerBounds()).contains(Void.class))
    );
  }

  private static Stream<Field> memberVariablesInTypeHierarchy(
    final TypeToken<?> reporterType
  ) {
    return reporterType
      .getTypes()
      .rawTypes()
      .stream()
      .flatMap(declaringType ->
        Arrays.stream(declaringType.getDeclaredFields())
      )
      .filter(field -> !field.isSynthetic());
  }

  private static String nameOf(final Field field) {
    return field.getDeclaringClass().getName() + "." + field.getName();
  }
}
