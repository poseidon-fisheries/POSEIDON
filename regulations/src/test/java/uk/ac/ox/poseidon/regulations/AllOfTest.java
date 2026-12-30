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

package uk.ac.ox.poseidon.regulations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.regulations.Factories.allOf;
import static uk.ac.ox.poseidon.regulations.Factories.forbiddenIf;
import static uk.ac.ox.poseidon.regulations.Factories.permittedIf;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;

class AllOfTest {

  private final Simulation simulation = Scenario.builder()
    .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
    .build()
    .startNewSimulation();
  private final SimulationScope<Void> simulationScope = SimulationScope.of(
    simulation
  );

  @SuppressWarnings("unchecked")
  private final Action<Object> action = mock(Action.class);

  private static final Regulations<Action<Object>> PERMITTING = a -> true;
  private static final Regulations<Action<Object>> FORBIDDING = a -> false;

  @Test
  void permitsAnActionOnlyWhenEveryRulePermitsIt() {
    assertThat(
      new AllOf<>(List.of(PERMITTING, PERMITTING)).isPermitted(action)
    ).isTrue();
    assertThat(
      new AllOf<>(List.of(PERMITTING, FORBIDDING)).isPermitted(action)
    ).isFalse();
    assertThat(
      new AllOf<>(List.of(FORBIDDING, PERMITTING)).isPermitted(action)
    ).isFalse();
  }

  @Test
  void permitsEveryActionWhenThereAreNoRules() {
    assertThat(
      new AllOf<Action<Object>>(List.of()).isPermitted(action)
    ).isTrue();
  }

  @Test
  void stopsAtTheFirstRuleThatForbids() {
    final List<String> asked = new ArrayList<>();
    final Regulations<Action<Object>> first = a -> {
      asked.add("first");
      return false;
    };
    final Regulations<Action<Object>> second = a -> asked.add("second");

    assertThat(
      new AllOf<>(List.of(first, second)).isPermitted(action)
    ).isFalse();
    assertThat(asked).containsExactly("first");
  }

  @Test
  void allOfRulesGivesRules() {
    final AllOfFactory<
      SimulationScope<?>,
      Action<Object>
    > permittingRegulations = allOf(
      permittedIf(constant(true)),
      forbiddenIf(constant(false))
    );
    final AllOfFactory<
      SimulationScope<?>,
      Action<Object>
    > forbiddingRegulations = allOf(
      permittedIf(constant(true)),
      forbiddenIf(constant(true))
    );

    assertThat(
      resolve(permittingRegulations, simulationScope).get().isPermitted(action)
    ).isTrue();
    assertThat(
      resolve(forbiddingRegulations, simulationScope).get().isPermitted(action)
    ).isFalse();
  }
}
