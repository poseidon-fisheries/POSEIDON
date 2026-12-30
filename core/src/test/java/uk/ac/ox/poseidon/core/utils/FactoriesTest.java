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

package uk.ac.ox.poseidon.core.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.Factories.runId;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.core.utils.Factories.listOf;
import static uk.ac.ox.poseidon.core.utils.Factories.object;
import static uk.ac.ox.poseidon.core.utils.Factories.pair;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

class FactoriesTest {

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
    .build()
    .startNewSimulation();
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);

  @Test
  void listOfFactoriesResolvesEachInOrder() {
    final ListOfFactory<Scope, Object> factory = listOf(object("a"), object(1));

    assertThat(resolve(factory, GLOBAL_SCOPE).get()).containsExactly("a", 1);
  }

  @Test
  void listOfMixesFactoriesOfDifferentLevels() {
    final ListOfFactory<SimulationScope<?>, Object> factory = listOf(
      object(1),
      runId()
    );

    assertThat(resolve(factory, scope).get()).containsExactly(
      1,
      simulation.getId()
    );
  }

  @Test
  void listOfMixesFactoriesOfDifferentLevelsGivenAsAList() {
    final ListOfFactory<SimulationScope<?>, Object> factory = listOf(
      List.of(object(1), runId())
    );

    assertThat(resolve(factory, scope).get()).containsExactly(
      1,
      simulation.getId()
    );
  }

  @Test
  void pairResolvesBothInputs() {
    assertThat(
      resolve(pair(object("a"), object(1)), GLOBAL_SCOPE).get()
    ).isEqualTo(Pair.of("a", 1));
  }

  @Test
  void runIdIsTheSimulationsId() {
    assertThat(resolve(runId(), scope).get()).isEqualTo(simulation.getId());
  }
}
