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
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.core.utils.Factories.prefixedId;

import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Agent;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

class PrefixedIdTest {

  private final Simulation first = newSimulation();
  private final Simulation second = newSimulation();
  private final Agent agent = mock(Agent.class);
  private final Agent otherAgent = mock(Agent.class);

  private static Simulation newSimulation() {
    return Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .build()
      .startNewSimulation();
  }

  @AfterEach
  void finish() {
    first.finish();
    second.finish();
  }

  @Test
  void eachCallGivesTheNextIdWhateverTheContextAndWhateverItMaps() {
    final PrefixedId ids = new PrefixedId(new IdSequence("P"));

    assertThat(ids.apply(null, null)).isEqualTo("P0");
    assertThat(ids.apply("a", 1)).isEqualTo("P1");
    assertThat(ids.apply(null, 1)).isEqualTo("P2");
  }

  @Test
  void consumersOfOneFactoryShareASequenceWithinASimulation() {
    final PrefixedIdFactory factory = prefixedId("V");
    final SimulationScope<Void> scope = SimulationScope.of(first);

    final Reporter<Object, Object, String> one = resolve(factory, scope).get();
    final Reporter<Object, Object, String> other = resolve(
      factory,
      scope
    ).get();

    assertThat(one.apply(null, "Benoa")).isEqualTo("V0");
    assertThat(other.apply(null, "Kupang")).isEqualTo("V1");
  }

  @Test
  void theSequenceDoesNotStartAgainForEachAgent() {
    final PrefixedIdFactory factory = prefixedId("id");
    final SimulationScope<Void> scope = SimulationScope.of(first);

    final var ids = Stream.of(agent, otherAgent)
      .map(askingAgent ->
        resolve(factory, AgentScope.of(scope, askingAgent)).get()
      )
      .map(reporter -> reporter.apply(null, null));

    assertThat(ids).containsExactly("id0", "id1");
  }

  @Test
  void eachSimulationStartsItsOwnSequence() {
    final PrefixedIdFactory factory = prefixedId("V");

    resolve(factory, SimulationScope.of(first)).get().apply(null, null);

    assertThat(
      resolve(factory, SimulationScope.of(second)).get().apply(null, null)
    ).isEqualTo("V0");
  }
}
