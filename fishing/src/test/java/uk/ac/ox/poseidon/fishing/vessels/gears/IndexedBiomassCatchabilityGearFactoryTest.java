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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.quantities.Factories.massOf;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class IndexedBiomassCatchabilityGearFactoryTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);
  private final AgentScope<Vessel> scope = AgentScope.of(
    SimulationScope.of(simulation),
    vessel
  );

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getFactoryComponents()).thenReturn(new Components());
  }

  @Test
  void expectsTheDurationItIsGivenBesideAVaryingOne() {
    final ReporterFactory<Scope, Object, Object, Duration> duration =
      globalReporter((context, _) -> Duration.ofHours(1));
    final Factory<Scope, Collection<? extends Species>> species = globally(
      List.of(new Species("COD", "adult", "Cod"))
    );
    final var factory = Factories.indexedBiomassCatchabilityGear(
      duration,
      globally(Duration.ofHours(2)),
      species,
      globalReporter((Object _, Species _) -> 0.5),
      massOf(1, KILOGRAM)
    );

    final var gear = resolve(factory, scope).get();

    assertThat(gear.getExpectedFishingEventDuration()).isEqualTo(
      Duration.ofHours(2)
    );
  }

  @Test
  void expectsItsConstantDuration() {
    final Factory<Scope, Collection<? extends Species>> species = globally(
      List.of(new Species("COD", "adult", "Cod"))
    );
    final var factory = Factories.indexedBiomassCatchabilityGear(
      globally(Duration.ofHours(3)),
      species,
      globalReporter((Object _, Species _) -> 0.5),
      massOf(1, KILOGRAM)
    );

    final var gear = resolve(factory, scope).get();

    assertThat(gear.getExpectedFishingEventDuration()).isEqualTo(
      Duration.ofHours(3)
    );
    assertThat(gear.getFishingEventDurationSupplier().get()).isEqualTo(
      Duration.ofHours(3)
    );
  }

  @Test
  void appliesFunctionPerSpecies() {
    final ReporterFactory<Scope, Object, Object, Duration> duration =
      globalReporter((context, _) -> Duration.ofHours(1));
    final Factory<Scope, Collection<? extends Species>> species = globally(
      List.of(new Species("COD", "adult", "Cod"))
    );
    final var factory = Factories.indexedBiomassCatchabilityGear(
      duration,
      globally(Duration.ofHours(1)),
      species,
      globalReporter((Object _, Species _) -> 0.5),
      massOf(1, KILOGRAM)
    );
    final var gear = resolve(factory, scope).get();
    assertThat(gear.getProportions().getDouble(0)).isEqualTo(0.5);
  }

  @Test
  void rejectsOutOfRangeProportions() {
    final ReporterFactory<Scope, Object, Object, Duration> duration =
      globalReporter((context, _) -> Duration.ofHours(1));
    final Factory<Scope, Collection<? extends Species>> species = globally(
      List.of(new Species("COD", "adult", "Cod"))
    );
    final var factory = Factories.indexedBiomassCatchabilityGear(
      duration,
      globally(Duration.ofHours(1)),
      species,
      globalReporter((Object _, Species _) -> 1.5),
      massOf(1, KILOGRAM)
    );
    assertThatThrownBy(() -> resolve(factory, scope).get()).isInstanceOf(
      IllegalArgumentException.class
    );
  }
}
