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

package uk.ac.ox.poseidon.fishing.regulations.predicates;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponent;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.regulations.Regulations;

/**
 * A {@link DerivedLevelFactory} for a {@link FishingCellLegalityChecker}.
 * Built via {@link Factories#fishingCellLegalityChecker}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class FishingCellLegalityCheckerFactory<S extends Scope>
  extends DerivedLevelFactory<S, Reporter<Vessel, Cell, Boolean>>
  implements ReporterFactory<S, Vessel, Cell, Boolean>
{

  private final VesselComponent<? extends Gear> gear;

  private final Factory<
    ? super S,
    ? extends Regulations<? super ExtendedFishingAction>
  > regulations;

  private final ReporterFactory<
    ? super S,
    ? super Vessel,
    ? super Cell,
    ? extends LocalDateTime
  > expectedFishingStart;

  @Override
  protected Reporter<Vessel, Cell, Boolean> newInstance(final S scope) {
    return new FishingCellLegalityChecker(
      gear,
      resolve(regulations, scope).get(),
      resolve(expectedFishingStart, scope).get()
    );
  }
}
