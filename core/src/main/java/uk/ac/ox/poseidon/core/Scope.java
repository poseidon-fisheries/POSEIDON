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

package uk.ac.ox.poseidon.core;

import static java.util.Objects.requireNonNull;

import java.util.function.Supplier;

/**
 * Marks the sharing/lifecycle boundary a
 * {@link ComponentFactory}-produced object belongs to. The base
 * class itself represents the global scope, shared by every
 * {@code ComponentFactory} invocation regardless of the simulation it's built
 * for; subclasses such as {@link SimulationScope} narrow that boundary to a
 * single simulation run.
 */
public class Scope {

  /**
   * The single global scope instance, used by factories whose output is shared
   * across every simulation built from a scenario (see
   * {@code GlobalLevelFactory}).
   */
  @SuppressWarnings("InstantiationOfUtilityClass")
  public static final Scope GLOBAL_SCOPE = new Scope();

  Scope() {}

  /**
   * Resolves an input for the owner at its level, building its component when
   * first resolved.
   *
   * @param input the source of the component
   * @param scope the asking scope
   * @param <S>   the type of the asking scope
   * @param <C>   the type of the component
   * @return a supplier of the resolved component
   * @throws IllegalArgumentException if the scope is wider than the input's
   *                                  level or the source kind is unknown
   */
  @SuppressWarnings("unchecked")
  public static <S extends Scope, C> Supplier<C> resolve(
    final ComponentSource<? super S, ? extends C> input,
    final S scope
  ) {
    return switch (requireNonNull(input)) {
      case final ComponentFactory<? super S, ?, ? extends C> factory -> {
        final C component = factory.get(scope);
        yield () -> component;
      }
      case final ComponentSelector<?, ?> selector -> {
        if (!(scope instanceof final AgentScope<?> agentScope)) {
          throw new IllegalArgumentException(
            selector +
              " requires an agent scope, got " +
              scope.getClass().getName()
          );
        }
        // The input type bounds the selector result by C.
        yield (Supplier<C>) agentScope
          .getFactoryComponents()
          .resolveSelection(selector, agentScope);
      }
      default -> throw new IllegalArgumentException(
        "Unknown component source: " + input.getClass().getName()
      );
    };
  }

  /**
   * @param level the class of the scope to widen to: this scope's own class,
   *              or a superclass of it
   * @return this scope, if it is of exactly class {@code level}; otherwise a
   *         scope of exactly that class over the same owners
   */
  final Scope widenedTo(final Class<? extends Scope> level) {
    return getClass() == level ? this : at(level);
  }

  /**
   * Each scope class with a narrower subclass constructs itself here, and
   * hands any wider level to its superclass.
   *
   * @param level a superclass of this scope's class
   * @return a scope of exactly class {@code level} over the same owners
   */
  protected Scope at(final Class<? extends Scope> level) {
    if (level != Scope.class) {
      throw new IllegalArgumentException(
        "No way to widen a " +
          getClass().getSimpleName() +
          " to a " +
          level.getSimpleName()
      );
    }
    return GLOBAL_SCOPE;
  }
}
