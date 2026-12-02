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

package uk.ac.ox.poseidon.fishing.travel;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.paths.PathLengthCalculator;

/**
 * A {@link AgentLevelFactory} counterpart of {@link TravelTimeHomeFromCell},
 * built via {@link Factories#travelTimeHomeFromCell(ComponentSource, Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TravelTimeHomeFromCellFactory
  extends AgentLevelFactory<Vessel, Reporter<Vessel, Cell, Duration>>
  implements
    ReporterFactory<AgentScope<? extends Vessel>, Vessel, Cell, Duration>
{

  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Engine
  > engine;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends PathLengthCalculator
  > pathLengthCalculator;

  @Override
  protected Reporter<Vessel, Cell, Duration> newInstance(
    final AgentScope<Vessel> scope
  ) {
    return new TravelTimeHomeFromCell(
      resolve(engine, scope),
      resolve(pathLengthCalculator, scope).get()
    );
  }
}
