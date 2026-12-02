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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.Money;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * A {@link DerivedLevelFactory} for a {@link TimeAtSeaCost}. Built via
 * {@link Factories#timeAtSeaCost}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TimeAtSeaCostFactory<S extends Scope>
  extends DerivedLevelFactory<S, Reporter<Vessel, Trip, Money>>
  implements ReporterFactory<S, Vessel, Trip, Money>
{

  private final ReporterFactory<
    ? super S,
    ? super Vessel,
    ? super Void,
    ? extends Money
  > hourlyCosts;

  @Override
  protected Reporter<Vessel, Trip, Money> newInstance(final S scope) {
    return new TimeAtSeaCost(resolve(hourlyCosts, scope).get());
  }
}
