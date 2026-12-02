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

package uk.ac.ox.poseidon.core.providers.constant;

import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.ContextLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link ContextLevelFactory} for a {@link Constant} of one answer of its
 * reporter: it contextualises the reporter in the scope it is asked in and
 * reads it once, at build, with no input. The constant then ignores its context
 * and input. Built via {@link Factories#frozen(ReporterFactory)}.
 * <p>
 * Its owner is that of the scope it is asked in, and the answer lasts for the
 * owner's lifetime: asked in a vessel's scope, it gives one answer per vessel;
 * asked in the simulation's, one per run. Every component of one owner given
 * the same factory reads the same answer, so two independent answers, such as
 * two random draws, take two factories. The reporter may read what its owner
 * has at build, such as its attributes, but nothing that is only available
 * later, such as its home port or position.
 *
 * @param <X> the context the reporter is read with
 * @param <R> the type of the result
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FrozenFactory<X, R>
  extends ContextLevelFactory<X, Reporter<Object, Object, R>>
  implements ReporterFactory<SimulationScope<? extends X>, Object, Object, R>
{

  private final @NonNull ReporterFactory<
    ? super SimulationScope<X>,
    ? super X,
    ? super Void,
    ? extends R
  > reporter;

  @Override
  protected Reporter<Object, Object, R> newInstance(
    final SimulationScope<X> scope
  ) {
    return new Constant<>(toSupplier(contextualised(scope, reporter)).get());
  }
}
