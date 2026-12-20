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

package uk.ac.ox.poseidon.fishing.choices;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import ec.util.MersenneTwisterFast;
import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;

/**
 * An {@link AgentLevelFactory} counterpart of {@link RandomPicker}, built via
 * {@link Factories#randomPicker}. It contextualises the candidates and
 * eligibility for the agent it is built for.
 *
 * @param <A> the type of the agents it builds for
 * @param <O> the option type
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RandomPickerFactory<A, O>
  extends AgentLevelFactory<A, Reporter<Object, Object, Optional<O>>>
  implements
    ReporterFactory<AgentScope<? extends A>, Object, Object, Optional<O>>
{

  private final ReporterFactory<
    ? super AgentScope<A>,
    ? super A,
    ? super Void,
    ? extends List<? extends O>
  > candidates;
  private final ReporterFactory<
    ? super AgentScope<A>,
    ? super A,
    ? super O,
    Boolean
  > optionEligibilityCriterion;
  private final Factory<
    ? super AgentScope<A>,
    ? extends MersenneTwisterFast
  > rng;

  @Override
  protected Reporter<Object, Object, Optional<O>> newInstance(
    final AgentScope<A> scope
  ) {
    return new RandomPicker<>(
      toSupplier(contextualised(scope, candidates)),
      contextualised(scope, optionEligibilityCriterion),
      resolve(rng, scope).get()
    );
  }
}
