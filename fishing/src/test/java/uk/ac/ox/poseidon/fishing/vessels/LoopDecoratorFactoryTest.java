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

package uk.ac.ox.poseidon.fishing.vessels;

import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.core.time.Factories.duration;
import static uk.ac.ox.poseidon.fishing.tasks.branches.Factories.doSequence;
import static uk.ac.ox.poseidon.fishing.tasks.decorators.Factories.repeatUntilFailure;
import static uk.ac.ox.poseidon.fishing.tasks.decorators.Factories.repeatUntilSuccess;
import static uk.ac.ox.poseidon.fishing.tasks.general.Factories.checkThat;
import static uk.ac.ox.poseidon.fishing.tasks.general.Factories.waitFor;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.HOME_PORT_CODE;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.portGridWithTheHomePort;

import com.badlogic.gdx.ai.btree.Task.Status;
import com.google.common.collect.ImmutableList;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import sim.engine.SimState;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.SimpleEventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.fishing.fields.VesselField;

final class LoopDecoratorFactoryTest {

  private final TemporalSchedule schedule = new TemporalSchedule(
    LocalDateTime.of(2000, 1, 1, 12, 0)
  );
  private final Simulation simulation = mock(Simulation.class);

  @ParameterizedTest
  @EnumSource(names = { "SUCCEEDED", "FAILED" })
  void aZeroTimeContinuingIterationReportsTheCurrentTimeAndVesselLabel(
    final Status continuingOutcome
  ) {
    when(simulation.getTemporalSchedule()).thenReturn(schedule);
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    final Fleet fleet = new Fleet(
      schedule,
      new SimpleEventManager(),
      mock(VesselField.class),
      portGridWithTheHomePort()
    );
    final boolean continueOnSuccess = continuingOutcome == SUCCEEDED;
    final var outcomes = new ArrayDeque<>(
      List.of(continueOnSuccess, !continueOnSuccess)
    );
    final var child = checkThat(globalReporter((_, _) -> outcomes.remove()));
    final var loop = continueOnSuccess
      ? repeatUntilFailure(child)
      : repeatUntilSuccess(child);
    final var specification = new VesselSpecification(
      SimulationScope.of(simulation),
      fleet,
      schedule,
      doSequence(waitFor(duration("PT1S")), loop),
      ImmutableList.of()
    );
    specification.create("V1", Optional.of(HOME_PORT_CODE), Map.of());
    final SimState simState = new SimState(0, schedule) {};

    assertThatIllegalStateException()
      .isThrownBy(() -> schedule.stepFor(simState, ofSeconds(2)))
      .withMessage(
        "At 2000-01-01T12:00:01, V1's loop iteration finished without any task taking time."
      );
  }
}
