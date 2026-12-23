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

package uk.ac.ox.poseidon.fishing.vessels.gears;

import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkUnitRange;

import java.time.Duration;
import java.util.Collection;
import javax.measure.Quantity;
import javax.measure.quantity.Mass;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * An {@link AgentLevelFactory} counterpart of
 * {@link IndexedBiomassCatchabilityGear}, built via
 * {@link Factories#indexedBiomassCatchabilityGear}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class IndexedBiomassCatchabilityGearFactory
  extends AgentLevelFactory<Vessel, IndexedBiomassCatchabilityGear>
{

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Vessel,
    ? super Void,
    Duration
  > fishingEventDurationSupplier;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Duration
  > expectedFishingEventDuration;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Collection<? extends Species>
  > species;

  private final ReporterFactory<
    ? super AgentScope<Vessel>,
    ? super Vessel,
    ? super Species,
    Double
  > proportionBySpecies;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends Quantity<Mass>
  > minimumCatchThreshold;

  @Override
  protected IndexedBiomassCatchabilityGear newInstance(
    final AgentScope<Vessel> scope
  ) {
    final var proportionBySpecies = contextualised(
      scope,
      this.proportionBySpecies
    );
    return new IndexedBiomassCatchabilityGear(
      SpeciesIndex.of(resolve(species, scope).get()).mapToDoubleArray(s ->
        checkUnitRange(proportionBySpecies.apply(s), "proportion")
      ),
      resolve(minimumCatchThreshold, scope)
        .get()
        .to(KILOGRAM)
        .getValue()
        .doubleValue(),
      toSupplier(contextualised(scope, fishingEventDurationSupplier)),
      resolve(expectedFishingEventDuration, scope).get()
    );
  }
}
