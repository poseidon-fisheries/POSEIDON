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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.catches.disposition.Factories.compositeCatchSorting;
import static uk.ac.ox.poseidon.fishing.catches.disposition.Factories.fixedRateDiscarding;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.biology.species.SpeciesIndex;
import uk.ac.ox.poseidon.biology.species.SpeciesIndexedDoubleArray;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class FixedRateDiscardingTest {

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel firstVessel = mock(Vessel.class);
  private final Vessel secondVessel = mock(Vessel.class);

  @Test
  void discardsPerSpeciesRatesFromRetained() {
    final Species a = new Species("A", null, null);
    final Species b = new Species("B", null, null);
    final SpeciesIndex index = SpeciesIndex.of(a, b);
    final Bucket retained = Bucket.of(new double[] { 10.0, 20.0 }, index);
    final SpeciesIndexedDoubleArray rates = SpeciesIndexedDoubleArray.of(
      new double[] { 0.5, 0.0 },
      index
    );

    final FixedRateDiscarding process = new FixedRateDiscarding(rates);
    final Bucket keptCatch = process.keep(retained, 0.0);

    assertThat(keptCatch.getKg(a)).isEqualTo(5.0);
    assertThat(keptCatch.getKg(b)).isEqualTo(20.0);
    assertThat(retained.subtract(keptCatch).getKg(a)).isEqualTo(5.0);
    assertThat(retained.subtract(keptCatch).getKg(b)).isEqualTo(0.0);
  }

  @Test
  void compositeCatchSortingIndexesRatesPerSpeciesForEachVessel() {
    final Species adult = new Species("A", "adult", null);
    final Species juvenile = new Species("A", "juvenile", null);
    final var catchSorting = compositeCatchSorting(
      fixedRateDiscarding(
        globally(Set.of(adult, juvenile)),
        globalReporter((Vessel vessel, Species species) ->
          adult.equals(species)
            ? (double) vessel.getAttributes().get("adult_rate")
            : 0.0
        )
      )
    );
    when(firstVessel.getFactoryComponents()).thenReturn(new Components());
    when(secondVessel.getFactoryComponents()).thenReturn(new Components());
    when(firstVessel.getAttributes()).thenReturn(Map.of("adult_rate", 0.25));
    when(secondVessel.getAttributes()).thenReturn(Map.of("adult_rate", 0.5));
    final var scope = SimulationScope.of(simulation);
    final var retained = Bucket.of(adult, 8.0).add(Bucket.of(juvenile, 4.0));

    final var firstSorting = resolve(
      catchSorting,
      AgentScope.of(scope, firstVessel)
    ).get();
    final var secondSorting = resolve(
      catchSorting,
      AgentScope.of(scope, secondVessel)
    ).get();

    assertThat(firstSorting.keep(retained, 0.0).getKg(adult)).isEqualTo(6.0);
    assertThat(secondSorting.keep(retained, 0.0).getKg(adult)).isEqualTo(4.0);
    assertThat(firstSorting.keep(retained, 0.0).getKg(juvenile)).isEqualTo(4.0);
    assertThat(secondSorting.keep(retained, 0.0).getKg(juvenile)).isEqualTo(
      4.0
    );
  }

  @Test
  void rejectsARateOutsideTheUnitRange() {
    final SpeciesIndex index = SpeciesIndex.of(new Species("A", null, null));

    assertThatThrownBy(() ->
      new FixedRateDiscarding(
        SpeciesIndexedDoubleArray.of(new double[] { 1.5 }, index)
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("discard rate");
  }
}
