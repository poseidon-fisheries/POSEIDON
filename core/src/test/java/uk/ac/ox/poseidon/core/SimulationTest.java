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

package uk.ac.ox.poseidon.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;

/**
 * A simulation starts once and finishes by running its final processes and
 * ending its components, after which they refuse further use.
 */
class SimulationTest {

  private final Simulation simulation = newScenario().startNewSimulation();

  private static Scenario newScenario() {
    return Scenario.builder()
      .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
      .build();
  }

  @Test
  void aStartedSimulationRefusesToStartAgain() {
    assertThatThrownBy(simulation::start)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("already started");
  }

  @Test
  void finishRunsEveryRegisteredFinalProcess() {
    final List<String> ran = new ArrayList<>();
    simulation.addFinalProcess(() -> ran.add("first"));
    simulation.addFinalProcess(() -> ran.add("second"));

    simulation.finish();

    assertThat(ran).containsExactly("first", "second");
  }

  @Test
  void finishEndsTheFactoryComponents() {
    simulation.finish();

    assertThatThrownBy(simulation.getFactoryComponents()::end)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("ended");
  }

  @Test
  void finishSealsTheSchedule() {
    simulation.finish();

    assertThat(simulation.schedule.isSealed()).isTrue();
  }

  @Test
  void startUnsealsTheSchedule() {
    final Simulation fresh = new Simulation(
      42,
      new TemporalSchedule(LocalDateTime.of(2000, 1, 1, 0, 0)),
      UUID.randomUUID()
    );
    fresh.schedule.seal();

    fresh.start();

    assertThat(fresh.schedule.isSealed()).isFalse();
  }

  @Test
  void stepForAdvancesTheScheduleByTheAmountGiven() {
    simulation.stepFor(Period.ofDays(3));

    assertThat(simulation.getTemporalSchedule().now()).isEqualTo(
      LocalDateTime.of(2000, 1, 4, 0, 0)
    );
  }

  @Test
  void logPrefixesTheMessageWithTheSimulationIdAndTimestamp() {
    final System.Logger logger = mock(System.Logger.class);

    Simulation.log(
      logger,
      System.Logger.Level.INFO,
      simulation,
      "{0} fish in {1}",
      "three",
      "the sea"
    );

    @SuppressWarnings("unchecked")
    final ArgumentCaptor<Supplier<String>> message = ArgumentCaptor.forClass(
      Supplier.class
    );
    verify(logger).log(eq(System.Logger.Level.INFO), message.capture());
    assertThat(message.getValue().get()).isEqualTo(
      simulation.getId() +
        " [" +
        simulation.getTemporalSchedule().getTimestamp() +
        "] three fish in the sea"
    );
  }
}
