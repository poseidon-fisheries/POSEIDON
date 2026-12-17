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

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.apache.commons.beanutils.PropertyUtils;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Scenario;

/**
 * Finds factories in a scenario's description by their address, in the syntax
 * of {@link Scenario#with(String, Object)}, so a test can replace a factory
 * without spelling out the path to it.
 */
public final class ScenarioAddresses {

  private ScenarioAddresses() {}

  /**
   * @param scenario  the scenario to search
   * @param criterion the test a factory must pass
   * @return the address of the first factory found breadth-first from the
   *         scenario's components that passes {@code criterion}
   * @throws IllegalArgumentException if no factory passes {@code criterion}
   */
  public static String addressOf(
    final Scenario scenario,
    final Predicate<Object> criterion
  ) {
    final Map<Object, Boolean> visited = new IdentityHashMap<>();
    final Deque<Map.Entry<String, Object>> queue = new ArrayDeque<>();
    scenario
      .getComponents()
      .forEach((name, component) ->
        queue.add(new SimpleImmutableEntry<>(name, component))
      );
    while (!queue.isEmpty()) {
      final var entry = queue.removeFirst();
      final String address = entry.getKey();
      final Object node = entry.getValue();
      if (node == null || visited.put(node, true) != null) {
        continue;
      }
      if (node instanceof ComponentSource<?, ?> && criterion.test(node)) {
        return address;
      }
      switch (node) {
        case final List<?> list -> {
          for (int i = 0; i < list.size(); i++) {
            queue.add(
              new SimpleImmutableEntry<>(address + "[" + i + "]", list.get(i))
            );
          }
        }
        case final Map<?, ?> map -> map.forEach((key, value) -> {
          if (key instanceof final String name) {
            queue.add(
              new SimpleImmutableEntry<>(address + "(" + name + ")", value)
            );
          }
        });
        case final ComponentSource<?, ?> source -> {
          for (final PropertyDescriptor property : properties(source)) {
            queue.add(
              new SimpleImmutableEntry<>(
                address + "." + property.getName(),
                propertyValue(source, property)
              )
            );
          }
        }
        default -> {
        }
      }
    }
    throw new IllegalArgumentException("No matching factory");
  }

  /**
   * @param <T>      the type of the factory the caller expects at the address
   * @param scenario the scenario to read
   * @param address  an address, as {@link #addressOf} gives
   * @return the factory at {@code address}
   * @throws IllegalArgumentException if the address does not lead to a value
   */
  @SuppressWarnings("unchecked")
  public static <T> T factoryAt(final Scenario scenario, final String address) {
    final int firstStep = address.indexOf('.');
    final Object component = scenario
      .getComponents()
      .get(firstStep < 0 ? address : address.substring(0, firstStep));
    try {
      return (T) (
        firstStep < 0
          ? component
          : PropertyUtils.getProperty(
              component,
              address.substring(firstStep + 1)
            )
      );
    } catch (final ReflectiveOperationException e) {
      throw new IllegalArgumentException(address, e);
    }
  }

  private static List<PropertyDescriptor> properties(final Object bean) {
    try {
      return Arrays.stream(
        Introspector.getBeanInfo(
          bean.getClass(),
          Object.class
        ).getPropertyDescriptors()
      )
        .filter(property -> property.getReadMethod() != null)
        .toList();
    } catch (final IntrospectionException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Object propertyValue(
    final Object bean,
    final PropertyDescriptor property
  ) {
    try {
      return property.getReadMethod().invoke(bean);
    } catch (final ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }
}
