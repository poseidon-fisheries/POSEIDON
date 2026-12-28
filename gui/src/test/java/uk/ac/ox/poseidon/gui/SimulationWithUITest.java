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

package uk.ac.ox.poseidon.gui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import sim.display.Console;
import sim.display.Controller;
import sim.engine.Schedule;
import sim.util.SimpleProperties;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;

class SimulationWithUITest {

  private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);

  @Test
  void modelTabPropertiesExposesTheEightOptionsDefaultingToTenMinutes() {
    final SimulationWithUI ui = new SimulationWithUI(
      () -> newScenario(START).startNewSimulation(1),
      List.of()
    );
    final Object inspectedObject = ui.getSimulationInspectedObject();
    final SimpleProperties properties =
      (SimpleProperties) SimpleProperties.getProperties(inspectedObject);
    final int propertyIndex = indexOfProperty(
      properties,
      "Model time per frame"
    );

    assertThat(inspectedObject).isInstanceOf(
      SimulationWithUI.ModelTabProperties.class
    );
    assertThat(propertyIndex).isGreaterThanOrEqualTo(0);
    assertThat(properties.getValue(propertyIndex)).isEqualTo(1);
    assertThat((String[]) properties.getDomain(propertyIndex)).containsExactly(
      "1 minute",
      "10 minutes",
      "30 minutes",
      "1 hour",
      "6 hours",
      "1 day",
      "1 week",
      "1 month"
    );
    final SimulationWithUI.ModelTabProperties modelTab =
      (SimulationWithUI.ModelTabProperties) inspectedObject;
    assertThatThrownBy(() ->
      modelTab.setModelTimePerFrameIndex(-1)
    ).isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() ->
      modelTab.setModelTimePerFrameIndex(8)
    ).isInstanceOf(IndexOutOfBoundsException.class);
  }

  @Test
  void advancesFramesAtRegularModelTimesThroughQuietPeriods() {
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusHours(1), _ -> {});
      return sim;
    }, List.of());
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    for (int i = 0; i < 7; i++) {
      assertThat(ui.step()).isTrue();
    }

    assertThat(frameTimes).containsExactly(
      START.plusMinutes(10),
      START.plusMinutes(20),
      START.plusMinutes(30),
      START.plusMinutes(40),
      START.plusMinutes(50),
      START.plusMinutes(60),
      START.plusMinutes(70)
    );
    assertThat(ui.step()).isFalse();
  }

  @Test
  void anchorsMonthlyFramesToTheRunsStartingDateTime() {
    final LocalDateTime januaryThirtyFirst = LocalDateTime.of(
      2026,
      1,
      31,
      0,
      0
    );
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(januaryThirtyFirst).startNewSimulation(
        1
      );
      sim
        .getTemporalSchedule()
        .scheduleOnce(januaryThirtyFirst.plusMonths(4), _ -> {});
      return sim;
    }, List.of());
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    for (int i = 0; i < 4; i++) {
      assertThat(ui.step()).isTrue();
    }

    assertThat(frameTimes).containsExactly(
      LocalDateTime.of(2026, 2, 28, 0, 0),
      LocalDateTime.of(2026, 3, 31, 0, 0),
      LocalDateTime.of(2026, 4, 30, 0, 0),
      LocalDateTime.of(2026, 5, 31, 0, 0)
    );
  }

  @Test
  void anchorsMonthlyFramesToALeapYearStart() {
    final LocalDateTime januaryThirtyFirst = LocalDateTime.of(
      2024,
      1,
      31,
      12,
      0
    );
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(januaryThirtyFirst).startNewSimulation(
        1
      );
      sim
        .getTemporalSchedule()
        .scheduleOnce(januaryThirtyFirst.plusMonths(3), _ -> {});
      return sim;
    }, List.of());
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    for (int i = 0; i < 3; i++) {
      assertThat(ui.step()).isTrue();
    }

    assertThat(frameTimes).containsExactly(
      LocalDateTime.of(2024, 2, 29, 12, 0),
      LocalDateTime.of(2024, 3, 31, 12, 0),
      LocalDateTime.of(2024, 4, 30, 12, 0)
    );
  }

  @Test
  void endsImmediatelyWhenTheScheduleIsEmpty() {
    final SimulationWithUI ui = new SimulationWithUI(
      () -> newScenario(START).startNewSimulation(1),
      List.of()
    );
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isFalse();
    assertThat(frameTimes).isEmpty();
  }

  @Test
  void drawsTheLastEventsFrameAndThenReturnsFalse() {
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMinutes(3), _ -> {});
      return sim;
    }, List.of());
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(START.plusMinutes(10));
    assertThat(ui.step()).isFalse();
  }

  @Test
  void runsSameMomentEventsAndDrawsAtTheKillTimeBeforeEnding() {
    final AtomicBoolean siblingRan = new AtomicBoolean(false);
    final LocalDateTime killTime = START.plusMinutes(3);
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      final TemporalSchedule schedule = sim.getTemporalSchedule();
      schedule.scheduleOnce(killTime, _ -> sim.kill());
      schedule.scheduleOnce(killTime, _ -> siblingRan.set(true));
      schedule.scheduleOnce(START.plusMinutes(20), _ -> {});
      return sim;
    }, List.of());
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(siblingRan).isTrue();
    assertThat(frameTimes).containsExactly(killTime);
    assertThat(ui.step()).isFalse();
  }

  @Test
  void rethrowsIllegalStateExceptionsWhenTheScheduleIsNotKilled() {
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMinutes(3), _ -> {
        throw new IllegalStateException("model failure");
      });
      return sim;
    }, List.of());
    ui.start();

    assertThatThrownBy(ui::step)
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("model failure");
  }

  @Test
  void keepsSelectedOptionAcrossRestartsAndRecountsFramesFromNewStart() {
    final AtomicReference<LocalDateTime> startDateTime = new AtomicReference<>(
      START
    );
    final Supplier<Simulation> supplier = () -> {
      final LocalDateTime runStart = startDateTime.get();
      final Simulation sim = newScenario(runStart).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(runStart.plusDays(3), _ -> {});
      return sim;
    };
    final SimulationWithUI ui = new SimulationWithUI(supplier, List.of());
    final SimulationWithUI.ModelTabProperties properties =
      (SimulationWithUI.ModelTabProperties) ui.getSimulationInspectedObject();
    setModelTimePerFrame(ui, "1 hour");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );
    ui.step();
    ui.finish();

    final LocalDateTime secondStart = LocalDateTime.of(2026, 5, 10, 6, 15);
    startDateTime.set(secondStart);
    ui.start();
    frameTimes.clear();
    ui.step();
    ui.step();

    assertThat(properties.getModelTimePerFrameIndex()).isEqualTo(3);
    assertThat(frameTimes).containsExactly(
      secondStart.plusHours(1),
      secondStart.plusHours(2)
    );
  }

  @Test
  void finishesInFlightFrameAfterChangeThenAlignsToNewStepFromStart() {
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusDays(10), _ -> {});
      return sim;
    }, List.of());
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    final LocalDateTime switchTime = START.plusDays(4)
      .plusHours(14)
      .plusMinutes(30);
    while (
      ((Simulation) ui.state).getTemporalSchedule().now().isBefore(switchTime)
    ) {
      ui.step();
    }
    final Console console = mockConsole();
    when(console.getWhenShouldPauseTime()).thenReturn(
      (double) Duration.between(START, switchTime.plusMinutes(5)).getSeconds()
    );
    ui.controller = console;
    frameTimes.clear();
    // Pause mid-frame at 14:35 on the way to 14:40.
    ui.step();
    assertThat(frameTimes).containsExactly(switchTime.plusMinutes(5));

    when(console.getWhenShouldPauseTime()).thenReturn(
      Schedule.AFTER_SIMULATION
    );
    setModelTimePerFrame(ui, "1 day");
    frameTimes.clear();
    ui.step();
    ui.step();
    ui.step();

    assertThat(frameTimes).containsExactly(
      switchTime.plusMinutes(10),
      START.plusDays(5),
      START.plusDays(6)
    );
  }

  @Test
  void resumesToOriginalFrameTargetAfterAnInterruptBetweenStretches() {
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim
        .getTemporalSchedule()
        .scheduleOnce(START.plusMinutes(15), _ ->
          Thread.currentThread().interrupt()
        );
      sim.getTemporalSchedule().scheduleOnce(START.plusHours(2), _ -> {});
      return sim;
    }, List.of());
    setModelTimePerFrame(ui, "1 hour");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(Thread.interrupted()).isTrue();
    assertThat(frameTimes).isEmpty();
    assertThat(((Simulation) ui.state).getTemporalSchedule().now()).isEqualTo(
      START.plusMinutes(20)
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(START.plusHours(1));
  }

  @Test
  void stopsAtExactRoundedUpStopTimeWithoutDrawingBeforeFinish() {
    final Console console = mockConsole();
    final double stopTimeSeconds =
      Duration.between(START, START.plusDays(19)).getSeconds() + 0.3;
    when(console.getWhenShouldEndTime()).thenReturn(stopTimeSeconds);
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMonths(2), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(((Simulation) ui.state).getTemporalSchedule().now()).isEqualTo(
      START.plusDays(19).plusSeconds(1)
    );
    assertThat(frameTimes).isEmpty();

    ui.finish();
    verify(console).refresh();
  }

  @Test
  void pausesAtExactPauseTimeAndResumesToOriginalMonthlyFrame() {
    final Console console = mockConsole();
    final LocalDateTime pauseTime = START.plusDays(19);
    when(console.getWhenShouldPauseTime()).thenReturn(
      (double) Duration.between(START, pauseTime).getSeconds()
    );
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMonths(2), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(pauseTime);

    when(console.getWhenShouldPauseTime()).thenReturn(
      Schedule.AFTER_SIMULATION
    );
    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(pauseTime, START.plusMonths(1));
  }

  @Test
  void returnsWithoutAdvancingWhenStopThresholdIsAlreadyPassed() {
    final Console console = mockConsole();
    when(console.getWhenShouldEndTime()).thenReturn(60.0);
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusHours(1), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    ui.start();
    ui.step();
    final LocalDateTime timeBeforeResume = ((Simulation) ui.state)
      .getTemporalSchedule()
      .now();
    when(console.getWhenShouldEndTime()).thenReturn(60.0);
    when(console.getWhenShouldEnd()).thenReturn(Long.MAX_VALUE);

    assertThat(ui.step()).isTrue();
    assertThat(((Simulation) ui.state).getTemporalSchedule().now()).isEqualTo(
      timeBeforeResume
    );

    when(console.getWhenShouldEndTime()).thenReturn(Schedule.AFTER_SIMULATION);
    when(console.getWhenShouldEnd()).thenReturn(0L);
    assertThat(ui.step()).isTrue();
    assertThat(((Simulation) ui.state).getTemporalSchedule().now()).isEqualTo(
      timeBeforeResume
    );
  }

  @Test
  void ignoresPauseThresholdAlreadyPassedAtEntrySoStepAdvancesAWholeFrame() {
    final Console console = mockConsole();
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusHours(1), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 hour");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );
    when(console.getWhenShouldPauseTime()).thenReturn(0.0);
    when(console.getWhenShouldPause()).thenReturn(0L);

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(START.plusHours(1));
  }

  @Test
  void pausesAtNextStretchWhenPassedPauseTimeIsSetDuringAFrame() {
    final Console console = mockConsole();
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim
        .getTemporalSchedule()
        .scheduleOnce(START.plusMinutes(15), _ ->
          when(console.getWhenShouldPauseTime()).thenReturn(300.0)
        );
      sim.getTemporalSchedule().scheduleOnce(START.plusMonths(2), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(START.plusMinutes(20));
  }

  @Test
  void runsBeforeQueueOncePerFrameEvenAcrossAnInterrupt() {
    final AtomicBoolean interrupted = new AtomicBoolean(false);
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMinutes(15), _ -> {
        if (interrupted.compareAndSet(false, true)) {
          Thread.currentThread().interrupt();
        }
      });
      sim.getTemporalSchedule().scheduleOnce(START.plusHours(2), _ -> {});
      return sim;
    }, List.of());
    setModelTimePerFrame(ui, "1 hour");
    final List<LocalDateTime> beforeTimes = new ArrayList<>();
    final List<LocalDateTime> afterTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyBefore(state ->
      beforeTimes.add(((Simulation) state).getTemporalSchedule().now())
    );
    ui.scheduleRepeatingImmediatelyAfter(state ->
      afterTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(Thread.interrupted()).isTrue();
    assertThat(beforeTimes).containsExactly(START);
    assertThat(afterTimes).isEmpty();

    assertThat(ui.step()).isTrue();
    assertThat(beforeTimes).containsExactly(START);
    assertThat(afterTimes).containsExactly(START.plusHours(1));
  }

  @Test
  void pausesAtNextStretchWhenPassedPauseStepsIsSetDuringAFrame() {
    final Console console = mockConsole();
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim
        .getTemporalSchedule()
        .scheduleOnce(START.plusMinutes(15), _ ->
          when(console.getWhenShouldPause()).thenReturn(1L)
        );
      sim.getTemporalSchedule().scheduleOnce(START.plusMonths(2), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 month");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(START.plusMinutes(20));
  }

  @Test
  void finishesInFlightFrameAfterPauseFollowingTheLastEvent() {
    final Console console = mockConsole();
    final LocalDateTime pauseTime = START.plusMinutes(20);
    when(console.getWhenShouldPauseTime()).thenReturn(
      (double) Duration.between(START, pauseTime).getSeconds()
    );
    final SimulationWithUI ui = new SimulationWithUI(() -> {
      final Simulation sim = newScenario(START).startNewSimulation(1);
      sim.getTemporalSchedule().scheduleOnce(START.plusMinutes(5), _ -> {});
      return sim;
    }, List.of());
    ui.controller = console;
    setModelTimePerFrame(ui, "1 hour");
    final List<LocalDateTime> frameTimes = new ArrayList<>();
    ui.start();
    ui.scheduleRepeatingImmediatelyAfter(state ->
      frameTimes.add(((Simulation) state).getTemporalSchedule().now())
    );

    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(pauseTime);

    when(console.getWhenShouldPauseTime()).thenReturn(
      Schedule.AFTER_SIMULATION
    );
    assertThat(ui.step()).isTrue();
    assertThat(frameTimes).containsExactly(pauseTime, START.plusHours(1));
    assertThat(ui.step()).isFalse();
  }

  @Test
  void refreshesControllerOnFinishAndHandlesNullController() {
    final Controller controller = mock(Controller.class);
    final SimulationWithUI ui = new SimulationWithUI(
      () -> newScenario(START).startNewSimulation(1),
      List.of()
    );
    ui.start();
    ui.finish();
    verify(controller, never()).refresh();

    ui.controller = controller;
    ui.finish();
    verify(controller).refresh();
  }

  private static Scenario newScenario(final LocalDateTime startDateTime) {
    return new Scenario(startDateTime, Map.of());
  }

  private static Console mockConsole() {
    final Console console = mock(Console.class);
    when(console.getWhenShouldEndTime()).thenReturn(Schedule.AFTER_SIMULATION);
    when(console.getWhenShouldEnd()).thenReturn(Long.MAX_VALUE);
    when(console.getWhenShouldPauseTime()).thenReturn(
      Schedule.AFTER_SIMULATION
    );
    when(console.getWhenShouldPause()).thenReturn(Long.MAX_VALUE);
    return console;
  }

  private static void setModelTimePerFrame(
    final SimulationWithUI ui,
    final String label
  ) {
    final SimulationWithUI.ModelTabProperties properties =
      (SimulationWithUI.ModelTabProperties) ui.getSimulationInspectedObject();
    final String[] options = (String[]) properties.domModelTimePerFrameIndex();
    final int index = List.of(options).indexOf(label);
    assertThat(index).isGreaterThanOrEqualTo(0);
    properties.setModelTimePerFrameIndex(index);
  }

  private static int indexOfProperty(
    final SimpleProperties properties,
    final String name
  ) {
    return IntStream.range(0, properties.numProperties())
      .filter(i -> name.equals(properties.getName(i)))
      .findFirst()
      .orElse(-1);
  }
}
