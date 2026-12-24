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

import static com.google.common.base.Preconditions.checkArgument;

import java.util.function.Function;
import java.util.function.Supplier;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * A {@link DerivedLevelFactory} for a {@link Reporter}, and the base class of
 * every such factory. The reporter has nothing of its own: it answers from its
 * inputs and from the context it is asked about, and is shared as widely as its
 * inputs allow, by every run or by one. It is never an agent's.
 * <p>
 * The build receives a plain {@link Scope}, never an agent's, and gets two
 * kinds of source:
 * <ul>
 * <li>an input that is fixed when the reporter is built, with
 * {@link #resolve(Factory, Scope)}. It is every run's or one run's, and
 * counts towards the reporter's level, so everything the reporter uses from
 * a run is a property of the factory;
 * <li>a component of the agent the reporter is asked about, with
 * {@link #componentFromContext(ComponentSource)}. The property holding its
 * source is typed on that agent's {@link AgentScope}, and does not count
 * towards the reporter's level.
 * </ul>
 *
 * @param <C> the type of the context
 * @param <T> the type of the input
 * @param <R> the type of the result
 */
@NoArgsConstructor
@SuperBuilder(toBuilder = true)
public abstract class ReporterFactory<
  C,
  T,
  R
> extends DerivedLevelFactory<Scope, Reporter<C, T, R>> {

  // An input that gives this reporter an agent's level, or one that depends on
  // who asks, is refused here, before a build and by its own name.
  @Override
  final Class<? extends Scope> levelFor(final Scope scope) {
    final Class<? extends Scope> level = super.levelFor(scope);
    if (levelDependsOnAskingScope() || level == AgentScope.class) {
      inputs().forEach(input ->
        checkIsNotAgentLevel((ComponentFactory<?, ?, ?>) input)
      );
    }
    return level;
  }

  /**
   * Resolves an input that is fixed when the reporter is built. This hides
   * {@link Scope#resolve(ComponentSource, Scope)}, which would also accept what
   * is an agent's.
   *
   * @param input the factory of the input
   * @param scope the scope the build receives
   * @param <P>   the type of the input's component
   * @return a supplier of the input's component
   * @throws IllegalArgumentException if the input is an agent's, or its level
   *                                  depends on who asks for it
   */
  @SuppressWarnings("unchecked")
  protected static <P> Supplier<P> resolve(
    final Factory<? super SimulationScope<?>, ? extends P> input,
    final Scope scope
  ) {
    checkIsNotAgentLevel((ComponentFactory<?, ?, ?>) input);
    // An input of the run was counted in this reporter's level, so the scope is
    // then the run's.
    return Scope.resolve((Factory<Scope, ? extends P>) input, scope);
  }

  /**
   * Finds a component on the agent the reporter is asked about. The function
   * looks at the agent each time it is applied, so it follows a selector's
   * current selection. It never builds a component: it throws an
   * {@link IllegalStateException} for an agent that does not have it.
   *
   * @param source the source of the component, which is an agent's: a factory
   *               building one per agent, or a selector over such factories
   * @param <A>    the type of the agent the reporter is asked about
   * @param <P>    the type of the component
   * @return a function giving an agent's component
   * @throws IllegalArgumentException if the source, or an entry of a selector,
   *                                  gives a component that is not an agent's,
   *                                  or whose level depends on who asks for it
   */
  protected static <A extends Agent, P> Function<A, P> componentFromContext(
    final ComponentSource<? super AgentScope<A>, ? extends P> source
  ) {
    checkIsAgentLevel(source);
    return agent -> {
      final P component = agent
        .getFactoryComponents()
        .getCurrentComponent(source);
      if (component == null) {
        throw new IllegalStateException(
          "%s has no component from %s. List it among the additional components of its specification, or ask only agents that have it.".formatted(
            agent.getLabel(),
            nameOf(source)
          )
        );
      }
      return component;
    };
  }

  private static void checkIsAgentLevel(final ComponentSource<?, ?> source) {
    switch (source) {
      case final ComponentSelector<?, ?> selector -> selector
        .getEntries()
        .values()
        .forEach(ReporterFactory::checkIsAgentLevel);
      case final ComponentFactory<?, ?, ?> factory -> {
        checkLevelDoesNotDependOnAskingScope(factory);
        checkArgument(
          factory.levelFor(Scope.GLOBAL_SCOPE) == AgentScope.class,
          "The component from %s is shared by a run or by every run: a " +
            "reporter cannot look it up on the agent it is asked about.",
          nameOf(factory)
        );
      }
      default -> throw new IllegalArgumentException(
        "Unknown component source: " + nameOf(source)
      );
    }
  }

  // An input can accept any scope and yet be an agent's, through its own
  // inputs.
  private static void checkIsNotAgentLevel(
    final ComponentFactory<?, ?, ?> factory
  ) {
    checkLevelDoesNotDependOnAskingScope(factory);
    checkArgument(
      factory.levelFor(Scope.GLOBAL_SCOPE) != AgentScope.class,
      "The component from %s is an agent's: a reporter cannot take it as an " +
        "input, only look it up on the agent it is asked about.",
      nameOf(factory)
    );
  }

  private static void checkLevelDoesNotDependOnAskingScope(
    final ComponentFactory<?, ?, ?> factory
  ) {
    checkArgument(
      !factory.levelDependsOnAskingScope(),
      "The level of %s depends on who asks for it: a reporter cannot use it, " +
        "since it would not say whose component it gives.",
      nameOf(factory)
    );
  }

  // A factory prints every factory nested in it, which would drown a message.
  private static String nameOf(final ComponentSource<?, ?> source) {
    return source instanceof ComponentSelector
      ? source.toString()
      : source.getClass().getName();
  }
}
