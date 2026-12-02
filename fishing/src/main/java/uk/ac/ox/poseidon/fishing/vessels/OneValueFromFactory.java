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

package uk.ac.ox.poseidon.fishing.vessels;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.providers.constant.Constant;

/**
 * A {@link VesselComponentScopeFactory} that asks the given reporter once per
 * vessel component, when built, and produces a {@link Constant} of that one
 * answer — a snapshot, not a live pass-through to the reporter, so a random
 * draw, for instance, is drawn once for each component and kept: a property of
 * the component, drawn anew when the component is rebuilt. The reporter is
 * asked with no context. Its level is declared, not derived: asking the
 * reporter can change the state it reads (a draw moves the random number
 * generator), so the level says how many times it is asked. Built via
 * {@link Factories#oneValueFrom(ReporterFactory)}.
 *
 * @param <R> the type of the result
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class OneValueFromFactory<R>
  extends VesselComponentScopeFactory<Reporter<Object, Object, R>>
  implements ReporterFactory<VesselComponentScope, Object, Object, R>
{

  private final ReporterFactory<
    ? super VesselComponentScope,
    ? super Void,
    ? super Void,
    ? extends R
  > delegate;

  @Override
  protected Reporter<Object, Object, R> newInstance(
    final VesselComponentScope scope
  ) {
    return new Constant<>(resolve(delegate, scope).get().apply(null, null));
  }
}
