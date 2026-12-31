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

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.mockito.Mockito.mock;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.reflect.ClassPath;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import uk.ac.ox.poseidon.core.Factory;

/**
 * Checks on every public static helper in the {@code Factories} classes of a
 * package: that it returns an object rather than null, and that the factory it
 * returns is named after it. The first runs each helper, so that PIT can tell a
 * helper whose result was replaced by null; it does not check that a helper
 * passes its arguments on in the right places, which a test of the helper has
 * to do.
 */
public final class FactoriesHelpers {

  private static final Map<Class<?>, Object> JDK_TEST_VALUES_BY_TYPE = Map.of(
    LocalDate.class,
    LocalDate.of(2026, 1, 1),
    LocalDateTime.class,
    LocalDateTime.of(2026, 1, 1, 0, 0),
    Period.class,
    Period.ofDays(1)
  );

  private FactoriesHelpers() {}

  static Object jdkTestValue(final Class<?> type) {
    return JDK_TEST_VALUES_BY_TYPE.get(type);
  }

  /**
   * @param packagePrefix the package, and its subpackages, whose
   *                      {@code Factories} classes to check
   * @return one test per public static helper, which calls it with mocks and
   *         default values for its arguments
   */
  public static Stream<DynamicTest> everyHelperBuildsItsResult(
    final String packagePrefix
  ) throws IOException {
    return everyHelperBuildsItsResult(packagePrefix, method -> false);
  }

  /**
   * @param packagePrefix      the package, and its subpackages, whose
   *                           {@code Factories} classes to check
   * @param exclusionCriterion the helpers to leave out, because they read or
   *                           parse their arguments, so that none of the
   *                           default values suits them: a test of their own
   *                           has to cover them
   * @return one test per public static helper not excluded, which calls it
   *         with mocks and default values for its arguments
   * @throws AssertionError if there is no helper to check, as when
   *                        {@code packagePrefix} names no package
   */
  public static Stream<DynamicTest> everyHelperBuildsItsResult(
    final String packagePrefix,
    final Predicate<? super Method> exclusionCriterion
  ) throws IOException {
    return helpersIn(packagePrefix, exclusionCriterion)
      .stream()
      .map(method ->
        dynamicTest(method.toGenericString(), () ->
          checkThatHelperBuildsItsResult(method)
        )
      );
  }

  /**
   * @param packagePrefix the package, and its subpackages, whose
   *                      {@code Factories} classes to check
   * @return the same as {@link #everyFactoryIsNamedAfterItsHelper(String, Set)}
   *         with no helper left out
   */
  public static Stream<DynamicTest> everyFactoryIsNamedAfterItsHelper(
    final String packagePrefix
  ) throws IOException {
    return everyFactoryIsNamedAfterItsHelper(packagePrefix, Set.of());
  }

  /**
   * @param packagePrefix       the package, and its subpackages, whose
   *                            {@code Factories} classes to check
   * @param excludedHelperNames the names of the helpers to leave out
   * @return one test per factory class of the package that helpers of only one
   *         name return, which checks that the factory is named after them. A
   *         factory that helpers of several names return is named for what they
   *         have in common, which no test can judge.
   * @throws AssertionError if there is no helper to check, as when
   *                        {@code packagePrefix} names no package
   */
  public static Stream<DynamicTest> everyFactoryIsNamedAfterItsHelper(
    final String packagePrefix,
    final Set<String> excludedHelperNames
  ) throws IOException {
    final Map<Class<?>, Set<String>> helperNamesByFactoryClass = helpersIn(
      packagePrefix,
      method -> excludedHelperNames.contains(method.getName())
    )
      .stream()
      .filter(method -> Factory.class.isAssignableFrom(method.getReturnType()))
      .filter(method ->
        method
          .getReturnType()
          .getName()
          .startsWith(packagePrefix + ".")
      )
      .collect(
        groupingBy(
          Method::getReturnType,
          LinkedHashMap::new,
          mapping(Method::getName, toSet())
        )
      );
    return helperNamesByFactoryClass
      .entrySet()
      .stream()
      .filter(entry -> entry.getValue().size() == 1)
      .map(entry -> {
        final String helperName = entry.getValue().iterator().next();
        return dynamicTest(helperName, () ->
          assertThat(entry.getKey().getSimpleName()).isEqualTo(
            factoryNameFor(helperName)
          )
        );
      });
  }

  private static String factoryNameFor(final String helperName) {
    return (
      Character.toUpperCase(helperName.charAt(0)) +
      helperName.substring(1) +
      "Factory"
    );
  }

  private static List<Method> helpersIn(
    final String packagePrefix,
    final Predicate<? super Method> exclusionCriterion
  ) throws IOException {
    final List<Method> helpers = ClassPath.from(
      FactoriesHelpers.class.getClassLoader()
    )
      .getTopLevelClassesRecursive(packagePrefix)
      .stream()
      .filter(info -> info.getSimpleName().equals("Factories"))
      .map(ClassPath.ClassInfo::load)
      .flatMap(clazz -> Arrays.stream(clazz.getDeclaredMethods()))
      .filter(method -> Modifier.isPublic(method.getModifiers()))
      .filter(method -> Modifier.isStatic(method.getModifiers()))
      .filter(method -> !exclusionCriterion.test(method))
      .sorted(
        Comparator.comparing((Method method) ->
          method.getDeclaringClass().getName()
        ).thenComparing(Method::toGenericString)
      )
      .toList();
    assertThat(helpers)
      .as("Factories helpers under %s", packagePrefix)
      .isNotEmpty();
    return helpers;
  }

  private static void checkThatHelperBuildsItsResult(final Method method)
    throws Exception {
    final Object result = method.invoke(
      null,
      Arrays.stream(method.getParameterTypes())
        .map(FactoriesHelpers::argumentOf)
        .toArray()
    );

    assertThat(result).isNotNull();
  }

  static Object argumentOf(final Class<?> type) {
    final Object argument;
    if (type == boolean.class) {
      argument = false;
    } else if (type == char.class) {
      argument = 'x';
    } else if (type == byte.class) {
      argument = (byte) 1;
    } else if (type == short.class) {
      argument = (short) 1;
    } else if (type == int.class) {
      argument = 1;
    } else if (type == long.class) {
      argument = 1L;
    } else if (type == float.class) {
      argument = 1f;
    } else if (type == double.class) {
      argument = 1.0;
    } else if (type == Integer.class) {
      argument = 1;
    } else if (type == Double.class) {
      argument = 1.0;
    } else if (type == String.class || type == Object.class) {
      // An argument typed by a type parameter must be a literal
      argument = "x";
    } else if (JDK_TEST_VALUES_BY_TYPE.containsKey(type)) {
      argument = jdkTestValue(type);
    } else if (type.isArray()) {
      argument = Array.newInstance(type.getComponentType(), 0);
    } else if (type.isEnum()) {
      argument = type.getEnumConstants()[0];
    } else if (emptyCollection(type) != null) {
      // A mocked collection copies as null, so that copying it fails
      argument = emptyCollection(type);
    } else if (type.isSealed()) {
      // A sealed type cannot be mocked, but one of its subtypes can
      argument = argumentOf(type.getPermittedSubclasses()[0]);
    } else {
      argument = mock(type);
    }
    return argument;
  }

  private static Object emptyCollection(final Class<?> type) {
    return type == Object.class
      ? null
      : Stream.<Object>of(
          ImmutableList.of(),
          ImmutableSet.of(),
          ImmutableMap.of()
        )
          .filter(type::isInstance)
          .findFirst()
          .orElse(null);
  }
}
