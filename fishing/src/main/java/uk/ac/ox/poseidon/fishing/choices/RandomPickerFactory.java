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
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of {@link RandomPicker}, built via
 * {@link Factories#randomPicker}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RandomPickerFactory<O>
  extends AgentLevelFactory<Vessel, Reporter<Vessel, Object, Optional<O>>>
  implements
    ReporterFactory<AgentScope<? extends Vessel>, Vessel, Object, Optional<O>>
{

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Vessel,
    ? super Void,
    ? extends List<? extends O>
  > candidates;
  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Vessel,
    ? super O,
    Boolean
  > optionEligibilityCriteria;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends MersenneTwisterFast
  > rng;

  @Override
  protected Reporter<Vessel, Object, Optional<O>> newInstance(
    final AgentScope<Vessel> scope
  ) {
    return new RandomPicker<>(
      resolve(candidates, scope).get(),
      resolve(optionEligibilityCriteria, scope).get(),
      resolve(rng, scope).get()
    );
  }
}
