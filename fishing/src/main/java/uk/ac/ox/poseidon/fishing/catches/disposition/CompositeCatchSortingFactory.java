/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.fishing.catches.disposition;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableList;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of
 * {@link CompositeCatchSorting}, built via
 * {@link Factories#compositeCatchSorting}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class CompositeCatchSortingFactory
  extends AgentLevelFactory<Vessel, CompositeCatchSorting>
{

  @Singular
  private final ImmutableList<
    Factory<? super AgentScope<Vessel>, ? extends CatchSorting>
  > steps;

  /** @param steps the steps to chain, in order */
  @SafeVarargs
  @SuppressWarnings("varargs")
  CompositeCatchSortingFactory(
    final Factory<? super AgentScope<Vessel>, ? extends CatchSorting>... steps
  ) {
    this(ImmutableList.copyOf(steps));
  }

  /**
   * @return a {@link CompositeCatchSorting} chaining every resolved step,
   *         in order
   */
  @Override
  protected CompositeCatchSorting newInstance(final AgentScope<Vessel> scope) {
    return new CompositeCatchSorting(
      steps
        .stream()
        .map(f -> resolve(f, scope).get())
        .collect(toImmutableList())
    );
  }
}
