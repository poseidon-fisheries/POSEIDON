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

package uk.ac.ox.poseidon.fishing.catches.disposition;

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import java.util.Collection;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * Factories for catch sorting and discard mortality.
 */
@SuppressWarnings({ "varargs", "overloads" })
public final class Factories {

  private Factories() {}

  /**
   * @param species       the species to index rates over
   * @param rateBySpecies the proportion of retained catch to discard, per
   *                     species, asked with the vessel as context;
   *                     evaluated once when built
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link FixedRateDiscarding}
   * @see FixedRateDiscarding
   */
  public static FixedRateDiscardingFactory fixedRateDiscarding(
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Collection<? extends Species>
    > species,
    final ReporterFactory<
      ? super AgentScope<Vessel>,
      ? super Vessel,
      ? super Species,
      Double
    > rateBySpecies
  ) {
    return new FixedRateDiscardingFactory(species, rateBySpecies);
  }

  /**
   * @param species the species to index rates over
   * @param rate    the rate, the same for every species
   * @return the same as {@link #fixedRateDiscarding(Factory, ReporterFactory)},
   *         with a constant {@code rate}
   */
  public static FixedRateDiscardingFactory fixedRateDiscarding(
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Collection<? extends Species>
    > species,
    final double rate
  ) {
    return fixedRateDiscarding(species, constant(rate));
  }

  /**
   * @param species       the species to index rates over
   * @param rateBySpecies the discard mortality rate, per species; evaluated
   *                     once when built, so later input changes are not seen
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for an
   *         {@link IndexedDiscardMortality}
   * @see IndexedDiscardMortality
   */
  public static IndexedDiscardMortalityFactory indexedDiscardMortality(
    final Factory<
      ? super SimulationScope<Void>,
      ? extends Collection<? extends Species>
    > species,
    final ReporterFactory<
      ? super SimulationScope<Void>,
      ? super Void,
      ? super Species,
      Double
    > rateBySpecies
  ) {
    return new IndexedDiscardMortalityFactory(species, rateBySpecies);
  }

  /**
   * @param steps the steps to chain, in order
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link CompositeCatchSorting}
   * @see CompositeCatchSorting
   */
  @SafeVarargs
  public static CompositeCatchSortingFactory compositeCatchSorting(
    final Factory<? super AgentScope<Vessel>, ? extends CatchSorting>... steps
  ) {
    return new CompositeCatchSortingFactory(steps);
  }

  /**
   * @param selectedSpecies the species allowed to stay retained
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link SelectedSpeciesRetention}
   * @see SelectedSpeciesRetention
   */
  public static SelectedSpeciesRetentionFactory selectedSpeciesRetention(
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends Collection<? extends Species>
    > selectedSpecies
  ) {
    return new SelectedSpeciesRetentionFactory(selectedSpecies);
  }

  /**
   * @param mortalityRate the fraction of discards that dies, in [0, 1]
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for a
   *         {@link UniformDiscardMortality}
   * @see UniformDiscardMortality
   */
  public static UniformDiscardMortalityFactory uniformDiscardMortality(
    final double mortalityRate
  ) {
    return UniformDiscardMortalityFactory.builder()
      .mortalityRate(mortalityRate)
      .build();
  }

  /**
   * @return an {@link uk.ac.ox.poseidon.core.AgentLevelFactory} for a
   *         {@link ProportionallyLimitingBiomassToHold}
   * @see ProportionallyLimitingBiomassToHold
   */
  public static ProportionallyLimitingBiomassToHoldFactory proportionallyLimitingBiomassToHold() {
    return new ProportionallyLimitingBiomassToHoldFactory();
  }
}
