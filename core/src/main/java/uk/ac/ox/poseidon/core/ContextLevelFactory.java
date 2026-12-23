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

package uk.ac.ox.poseidon.core;

import java.util.function.Function;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * Builds one component per context of the asking scope. The build receives
 * that same scope, and the component is held in the {@link Components} of
 * that scope's owner.
 * <p>
 * Use it for a product that is nobody's in the world being modelled and
 * contextualises a reporter, such as an allocator that filters cells. What is
 * an agent's or a run's declares that level and contextualises there.
 *
 * @param <X> the context used by the build
 * @param <C> the type of the component
 */
@NoArgsConstructor
@SuperBuilder(toBuilder = true)
public abstract class ContextLevelFactory<
  X,
  C
> extends ComponentFactory<
  SimulationScope<? extends X>,
  SimulationScope<X>,
  C
> {

  /**
   * @param scope the asking scope
   * @param input the reporter to resolve and contextualise
   * @return a function that applies the reporter with the scope's context
   */
  protected static <X, T, R> Function<T, R> contextualised(
    final SimulationScope<X> scope,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super T,
      ? extends R
    > input
  ) {
    return SimulationScope.contextualised(scope, input);
  }

  @Override
  final Class<? extends Scope> levelFor(final Scope scope) {
    return scope instanceof SimulationScope<?>
      ? scope.getClass()
      : SimulationScope.class;
  }

  @Override
  final boolean levelDependsOnAskingScope() {
    return true;
  }

  @Override
  protected final Class<? extends Scope> scopeClass() {
    throw new UnsupportedOperationException(
      "Context-level factories take the level of the asking scope"
    );
  }
}
