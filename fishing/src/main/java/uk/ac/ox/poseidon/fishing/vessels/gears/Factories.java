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

import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import java.time.Duration;
import java.util.Collection;
import javax.measure.Quantity;
import javax.measure.quantity.Mass;
import si.uom.quantity.VolumetricFlowRate;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * Factories for a vessel's {@link Gear} and reporters of its properties.
 */
@SuppressWarnings("overloads")
public final class Factories {

  private Factories() {}

  /**
   * @param proportion                   factory for the fraction of available
   *                                     biomass caught per species
   * @param minimumCatchThreshold        per-species catch below this is
   *                                     discarded down to zero
   * @param duration                     how long one fishing event takes, asked
   *                                     with the context of the build
   * @param expectedFishingEventDuration how long one fishing event is expected
   *                                     to take
   * @param fuelConsumptionRate          fuel burned per hour of fishing
   * @return a {@link uk.ac.ox.poseidon.core.ContextLevelFactory} for a
   *         {@link FixedBiomassProportionGear}
   * @see FixedBiomassProportionGear
   */
  public static <X> FixedBiomassProportionGearFactory<X> fixedBiomassProportionGear(
    final Factory<? super SimulationScope<X>, ? extends Double> proportion,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Void,
      Duration
    > duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Duration
    > expectedFishingEventDuration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<VolumetricFlowRate>
    > fuelConsumptionRate
  ) {
    return new FixedBiomassProportionGearFactory<>(
      proportion,
      minimumCatchThreshold,
      duration,
      expectedFishingEventDuration,
      fuelConsumptionRate
    );
  }

  /**
   * @param proportion                   the fraction of available biomass
   *                                     caught per species
   * @param minimumCatchThreshold        per-species catch below this is
   *                                     discarded down to zero
   * @param duration                     how long one fishing event takes, asked
   *                                     with the context of the build
   * @param expectedFishingEventDuration how long one fishing event is expected
   *                                     to take
   * @param fuelConsumptionRate          fuel burned per hour of fishing
   * @return a {@link uk.ac.ox.poseidon.core.ContextLevelFactory} for a
   *         {@link FixedBiomassProportionGear}, with a fixed proportion
   * @see FixedBiomassProportionGear
   */
  public static <X> FixedBiomassProportionGearFactory<X> fixedBiomassProportionGear(
    final double proportion,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Void,
      Duration
    > duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Duration
    > expectedFishingEventDuration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<VolumetricFlowRate>
    > fuelConsumptionRate
  ) {
    return fixedBiomassProportionGear(
      object(proportion),
      minimumCatchThreshold,
      duration,
      expectedFishingEventDuration,
      fuelConsumptionRate
    );
  }

  /**
   * @param duration                     how long one fishing event takes, read
   *                                     for the context of the build
   * @param expectedFishingEventDuration how long one fishing event is expected
   *                                     to take
   * @param species                      the species to index proportions over
   * @param proportionFunction           the fraction of available biomass
   *                                     caught, per species
   * @param minimumCatchThreshold        per-species catch below this is
   *                                     discarded down to zero
   * @return a {@link uk.ac.ox.poseidon.core.ContextLevelFactory} for an
   *         {@link IndexedBiomassCatchabilityGear}
   * @see IndexedBiomassCatchabilityGear
   */
  public static <X> IndexedBiomassCatchabilityGearFactory<X> indexedBiomassCatchabilityGear(
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Void,
      Duration
    > duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Duration
    > expectedFishingEventDuration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Collection<? extends Species>
    > species,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Species,
      Double
    > proportionFunction,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold
  ) {
    return new IndexedBiomassCatchabilityGearFactory<>(
      duration,
      expectedFishingEventDuration,
      species,
      proportionFunction,
      minimumCatchThreshold
    );
  }

  /**
   * @param proportion            factory for the fraction of available
   *                              biomass caught per species
   * @param minimumCatchThreshold per-species catch below this is discarded down
   *                              to zero
   * @param duration              how long every fishing event takes, and so
   *                              is expected to take
   * @param fuelConsumptionRate   fuel burned per hour of fishing
   * @return the same as the overload taking a {@link ReporterFactory} duration,
   *         with a constant {@code duration} that is also the expected one
   */
  public static <X> FixedBiomassProportionGearFactory<X> fixedBiomassProportionGear(
    final Factory<? super SimulationScope<X>, ? extends Double> proportion,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold,
    final Factory<? super SimulationScope<X>, ? extends Duration> duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<VolumetricFlowRate>
    > fuelConsumptionRate
  ) {
    return fixedBiomassProportionGear(
      proportion,
      minimumCatchThreshold,
      constant(duration),
      duration,
      fuelConsumptionRate
    );
  }

  /**
   * @param proportion            the fraction of available biomass caught per
   *                              species
   * @param minimumCatchThreshold per-species catch below this is discarded down
   *                              to zero
   * @param duration              how long every fishing event takes, and so
   *                              is expected to take
   * @param fuelConsumptionRate   fuel burned per hour of fishing
   * @return the same as the overload taking a {@link ReporterFactory} duration,
   *         with a constant {@code duration} that is also the expected one
   */
  public static <X> FixedBiomassProportionGearFactory<X> fixedBiomassProportionGear(
    final double proportion,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold,
    final Factory<? super SimulationScope<X>, ? extends Duration> duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<VolumetricFlowRate>
    > fuelConsumptionRate
  ) {
    return fixedBiomassProportionGear(
      proportion,
      minimumCatchThreshold,
      constant(duration),
      duration,
      fuelConsumptionRate
    );
  }

  /**
   * @param duration              how long every fishing event takes, and so
   *                              is expected to take
   * @param species               the species to index proportions over
   * @param proportionFunction    the fraction of available biomass caught, per
   *                              species
   * @param minimumCatchThreshold per-species catch below this is discarded down
   *                              to zero
   * @return the same as the overload taking a {@link ReporterFactory} duration,
   *         with a constant {@code duration} that is also the expected one
   */
  public static <X> IndexedBiomassCatchabilityGearFactory<X> indexedBiomassCatchabilityGear(
    final Factory<? super SimulationScope<X>, ? extends Duration> duration,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Collection<? extends Species>
    > species,
    final ReporterFactory<
      ? super SimulationScope<X>,
      ? super X,
      ? super Species,
      Double
    > proportionFunction,
    final Factory<
      ? super SimulationScope<X>,
      ? extends Quantity<Mass>
    > minimumCatchThreshold
  ) {
    return indexedBiomassCatchabilityGear(
      constant(duration),
      duration,
      species,
      proportionFunction,
      minimumCatchThreshold
    );
  }

  /**
   * @param gear the gear whose expected fishing-event duration to read
   * @return a {@link DerivedLevelFactory} for an
   *         {@link ExpectedFishingEventDuration}
   * @see ExpectedFishingEventDuration
   */
  public static <S extends Scope> ExpectedFishingEventDurationFactory<S> expectedFishingEventDuration(
    final ComponentSource<? super S, ? extends Gear> gear
  ) {
    return new ExpectedFishingEventDurationFactory<>(gear);
  }
}
