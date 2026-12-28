/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import static com.google.common.base.Preconditions.checkElementIndex;

import com.formdev.flatlaf.FlatLightLaf;
import com.google.common.collect.ImmutableList;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.TemporalAmount;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.Value;
import sim.display.Console;
import sim.display.Controller;
import sim.display.GUIState;
import sim.engine.Schedule;
import sim.engine.Steppable;
import sim.portrayal.Inspector;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;

/**
 * The MASON {@link GUIState} for a POSEIDON {@link Simulation}: on each
 * (re)start it builds a fresh simulation from {@code simulationSupplier} and
 * hands it to every registered {@link DisplayWrapper} to set up portrayals for.
 * Each {@link #step()} advances the model by one regular step of model time,
 * chosen in the console's Model tab, without adding anything to the schedule.
 */
public class SimulationWithUI extends GUIState {

  private static final Duration MAXIMUM_STRETCH = Duration.ofMinutes(10);
  private static final long WORK_BEFORE_YIELD_NANOS = 100_000_000L;
  private static final long YIELD_SLEEP_MILLIS = 1L;
  private static final int DEFAULT_MODEL_TIME_PER_FRAME_INDEX = 1;

  private static final ImmutableList<ModelTimePerFrameOption> MODEL_TIME_PER_FRAME_OPTIONS =
    ImmutableList.of(
      new ModelTimePerFrameOption("1 minute", Duration.ofMinutes(1)),
      new ModelTimePerFrameOption("10 minutes", Duration.ofMinutes(10)),
      new ModelTimePerFrameOption("30 minutes", Duration.ofMinutes(30)),
      new ModelTimePerFrameOption("1 hour", Duration.ofHours(1)),
      new ModelTimePerFrameOption("6 hours", Duration.ofHours(6)),
      new ModelTimePerFrameOption("1 day", Period.ofDays(1)),
      new ModelTimePerFrameOption("1 week", Period.ofWeeks(1)),
      new ModelTimePerFrameOption("1 month", Period.ofMonths(1))
    );

  private final ImmutableList<DisplayWrapper<?>> displayWrappers;
  private final Supplier<Simulation> simulationSupplier;
  private Simulation simulation;
  private volatile int modelTimePerFrameIndex =
    DEFAULT_MODEL_TIME_PER_FRAME_INDEX;
  // Target date-time of the frame being advanced toward, or null when no frame
  // is in progress.
  private LocalDateTime frameTarget;

  /**
   * @param simulationSupplier builds a fresh {@link Simulation} on each
   *                           (re)start
   * @param displayWrappers    the displays to set up and tear down alongside
   *                           the simulation
   */
  public SimulationWithUI(
    final Supplier<Simulation> simulationSupplier,
    final List<DisplayWrapper<?>> displayWrappers
  ) {
    this(simulationSupplier, ImmutableList.copyOf(displayWrappers));
  }

  /**
   * @param simulationSupplier builds a fresh {@link Simulation} on each
   *                           (re)start
   * @param displayWrappers    the displays to set up and tear down alongside
   *                           the simulation
   */
  public SimulationWithUI(
    final Supplier<Simulation> simulationSupplier,
    final ImmutableList<DisplayWrapper<?>> displayWrappers
  ) {
    super(simulationSupplier.get());
    this.simulationSupplier = simulationSupplier;
    this.displayWrappers = displayWrappers;
    FlatLightLaf.setup();
  }

  /**
   * Looked up by MASON's console via reflection (not an {@code @Override},
   * {@link GUIState} exposes no instance method for it) to label the
   * application window.
   *
   * @return {@code "POSEIDON"}
   */
  @SuppressFBWarnings("HSM")
  public static String getName() {
    return "POSEIDON";
  }

  /**
   * Builds a fresh {@link Simulation} from {@link #simulationSupplier} and sets
   * up portrayals on every registered {@link DisplayWrapper} for it.
   */
  @Override
  public void start() {
    this.simulation = simulationSupplier.get();
    super.state = this.simulation;
    this.frameTarget = null;
    displayWrappers.forEach(displayWrapper ->
      displayWrapper.setupPortrayals(simulation)
    );
  }

  /**
   * Advances the simulation to the next frame, counted from the run's starting
   * date-time by the chosen model time per frame, in stretches of at most ten
   * minutes so that the console can pause, stop or repaint between them.
   *
   * @return {@code false} once the schedule has nothing left to run or has been
   *         killed; {@code true} otherwise, including when returning early for
   *         a pause, stop or interrupt
   */
  @Override
  public boolean step() {
    final TemporalSchedule schedule = simulation.getTemporalSchedule();
    final Console console =
      controller instanceof final Console masonConsole ? masonConsole : null;
    final boolean canAdvance;
    if (
      schedule.isSealed() ||
      (frameTarget == null && schedule.scheduleComplete())
    ) {
      canAdvance = false;
    } else {
      canAdvance = true;
      advanceOneFrame(schedule, console);
    }
    return canAdvance;
  }

  /**
   * Calls {@link GUIState#finish()} and refreshes the controller so that every
   * display shows the moment the clock stopped at.
   */
  @Override
  public void finish() {
    super.finish();
    if (controller != null) {
      controller.refresh();
    }
  }

  /**
   * Opens MASON's console with its Save and Open menus disabled: they write
   * and read checkpoints by Java serialization, which a simulation does not
   * support.
   *
   * @return the console
   */
  @Override
  public Controller createController() {
    final Console console = new Console(this);
    console.setSaveMenuAllowed(false);
    console.setOpenMenuAllowed(false);
    console.setVisible(true);
    return console;
  }

  /**
   * Registers every {@link DisplayWrapper}'s window with {@code controller}.
   */
  @Override
  public void init(final Controller controller) {
    super.init(controller);
    displayWrappers.forEach(displayWrapper ->
      displayWrapper.init(controller, this)
    );
  }

  /**
   * @return a {@link ModelTabProperties} exposing the GUI's frame setting and
   *         the current simulation's properties, so the model inspector keeps
   *         working across restarts (see {@link ModelTabProperties}'s own doc)
   */
  @Override
  public Object getSimulationInspectedObject() {
    return new ModelTabProperties();
  }

  /**
   * @return the inherited inspector, marked volatile so it refreshes across
   *         simulation restarts
   */
  @Override
  public Inspector getInspector() {
    final Inspector inspector = super.getInspector();
    inspector.setVolatile(true);
    return inspector;
  }

  /**
   * Tears down every registered {@link DisplayWrapper} alongside the inherited
   * cleanup.
   */
  @Override
  public void quit() {
    super.quit();
    displayWrappers.forEach(DisplayWrapper::quit);
  }

  private void advanceOneFrame(
    final TemporalSchedule schedule,
    final Console console
  ) {
    final RunLimits entryLimits = readRunLimits(console);
    final double entryTimeInSeconds = schedule.getTime();
    final long entrySteps = schedule.getSteps();
    if (
      !isStopReached(entryTimeInSeconds, entrySteps, entryLimits) &&
      !Thread.currentThread().isInterrupted()
    ) {
      final boolean pauseTimeReachedAtEntry =
        entryTimeInSeconds >= entryLimits.getPauseTimeInSeconds();
      final boolean pauseStepsReachedAtEntry =
        entrySteps >= entryLimits.getPauseSteps();
      if (frameTarget == null) {
        frameTarget = nextFrameTarget(
          schedule.getStartingDateTime(),
          schedule.now(),
          MODEL_TIME_PER_FRAME_OPTIONS.get(
            modelTimePerFrameIndex
          ).getModelTimePerFrame()
        );
        runBeforeQueue();
      }
      final FrameAdvanceOutcome outcome = advanceInStretches(
        schedule,
        console,
        entryLimits,
        pauseTimeReachedAtEntry,
        pauseStepsReachedAtEntry
      );
      if (outcome == FrameAdvanceOutcome.FRAME_FINISHED) {
        frameTarget = null;
        runAfterQueue();
      } else if (outcome == FrameAdvanceOutcome.PAUSED_MID_FRAME) {
        runAfterQueue();
      }
    }
  }

  private FrameAdvanceOutcome advanceInStretches(
    final TemporalSchedule schedule,
    final Console console,
    final RunLimits entryLimits,
    final boolean pauseTimeReachedAtEntry,
    final boolean pauseStepsReachedAtEntry
  ) {
    FrameAdvanceOutcome outcome = null;
    long workStartNanos = System.nanoTime();
    while (outcome == null) {
      if (Thread.currentThread().isInterrupted()) {
        outcome = FrameAdvanceOutcome.INTERRUPTED;
      } else {
        final RunLimits limits = readRunLimits(console);
        final double timeInSeconds = schedule.getTime();
        final long steps = schedule.getSteps();
        if (isStopReached(timeInSeconds, steps, limits)) {
          outcome = FrameAdvanceOutcome.STOP_REACHED;
        } else if (
          isActivePauseReached(
            timeInSeconds,
            steps,
            limits,
            entryLimits,
            pauseTimeReachedAtEntry,
            pauseStepsReachedAtEntry
          )
        ) {
          outcome = schedule.now().isBefore(frameTarget)
            ? FrameAdvanceOutcome.PAUSED_MID_FRAME
            : FrameAdvanceOutcome.FRAME_FINISHED;
        } else if (!schedule.now().isBefore(frameTarget)) {
          outcome = FrameAdvanceOutcome.FRAME_FINISHED;
        } else {
          final LocalDateTime stretchTarget = stretchTarget(
            schedule,
            frameTarget,
            limits,
            entryLimits,
            pauseTimeReachedAtEntry
          );
          stepStretch(schedule, stretchTarget);
          if (schedule.isSealed()) {
            outcome = FrameAdvanceOutcome.FRAME_FINISHED;
          } else if (
            schedule.now().isBefore(frameTarget) &&
            System.nanoTime() - workStartNanos >= WORK_BEFORE_YIELD_NANOS
          ) {
            yieldToOtherThreads();
            if (Thread.currentThread().isInterrupted()) {
              outcome = FrameAdvanceOutcome.INTERRUPTED;
            }
            workStartNanos = System.nanoTime();
          }
        }
      }
    }
    return outcome;
  }

  private void stepStretch(
    final TemporalSchedule schedule,
    final LocalDateTime stretchTarget
  ) {
    try {
      schedule.stepUntil(simulation, stretchTarget);
    } catch (final IllegalStateException e) {
      if (!schedule.isSealed()) {
        throw e;
      }
    }
  }

  @SuppressFBWarnings(
    value = "USO_UNSAFE_OBJECT_SYNCHRONIZATION",
    justification = "Synchronises on state.schedule on purpose, matching MASON's GUIState.step() contract."
  )
  private void runBeforeQueue() {
    synchronized (state.schedule) {
      final Steppable[] steppables = Arrays.copyOf(before, beforeSize);
      beforeSize = 0;
      for (final Steppable steppable : steppables) {
        steppable.step(state);
      }
    }
  }

  @SuppressFBWarnings(
    value = "USO_UNSAFE_OBJECT_SYNCHRONIZATION",
    justification = "Synchronises on state.schedule on purpose, matching MASON's GUIState.step() contract."
  )
  private void runAfterQueue() {
    synchronized (state.schedule) {
      final Steppable[] steppables = Arrays.copyOf(after, afterSize);
      afterSize = 0;
      for (final Steppable steppable : steppables) {
        steppable.step(state);
      }
    }
  }

  private static void yieldToOtherThreads() {
    try {
      Thread.sleep(YIELD_SLEEP_MILLIS);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private static RunLimits readRunLimits(final Console console) {
    return console != null
      ? new RunLimits(
          console.getWhenShouldEndTime(),
          console.getWhenShouldEnd(),
          console.getWhenShouldPauseTime(),
          console.getWhenShouldPause()
        )
      : RunLimits.NONE;
  }

  private static boolean isStopReached(
    final double timeInSeconds,
    final long steps,
    final RunLimits limits
  ) {
    return (
      timeInSeconds >= limits.getStopTimeInSeconds() ||
      steps >= limits.getStopSteps()
    );
  }

  private static boolean isActivePauseReached(
    final double timeInSeconds,
    final long steps,
    final RunLimits limits,
    final RunLimits entryLimits,
    final boolean pauseTimeReachedAtEntry,
    final boolean pauseStepsReachedAtEntry
  ) {
    final boolean activePauseTimeReached =
      isPauseTimeActive(limits, entryLimits, pauseTimeReachedAtEntry) &&
      timeInSeconds >= limits.getPauseTimeInSeconds();
    final boolean activePauseStepsReached =
      isPauseStepsActive(limits, entryLimits, pauseStepsReachedAtEntry) &&
      steps >= limits.getPauseSteps();
    return activePauseTimeReached || activePauseStepsReached;
  }

  // A pause threshold already reached when step() began is ignored until it
  // changes, so the step button can still advance a whole frame; a new one
  // typed while heading toward a frame takes effect at the next check.
  private static boolean isPauseTimeActive(
    final RunLimits limits,
    final RunLimits entryLimits,
    final boolean pauseTimeReachedAtEntry
  ) {
    return (
      !pauseTimeReachedAtEntry ||
      Double.compare(
        limits.getPauseTimeInSeconds(),
        entryLimits.getPauseTimeInSeconds()
      ) != 0
    );
  }

  private static boolean isPauseStepsActive(
    final RunLimits limits,
    final RunLimits entryLimits,
    final boolean pauseStepsReachedAtEntry
  ) {
    return (
      !pauseStepsReachedAtEntry ||
      limits.getPauseSteps() != entryLimits.getPauseSteps()
    );
  }

  private static LocalDateTime stretchTarget(
    final TemporalSchedule schedule,
    final LocalDateTime frameTarget,
    final RunLimits limits,
    final RunLimits entryLimits,
    final boolean pauseTimeReachedAtEntry
  ) {
    final LocalDateTime uncappedStretchTarget = schedule.scheduleComplete()
      ? frameTarget
      : earlierOf(frameTarget, schedule.now().plus(MAXIMUM_STRETCH));
    final LocalDateTime targetCappedAtStop = capAtTimeInSeconds(
      uncappedStretchTarget,
      schedule,
      limits.getStopTimeInSeconds()
    );
    return isPauseTimeActive(limits, entryLimits, pauseTimeReachedAtEntry)
      ? capAtTimeInSeconds(
          targetCappedAtStop,
          schedule,
          limits.getPauseTimeInSeconds()
        )
      : targetCappedAtStop;
  }

  private static LocalDateTime earlierOf(
    final LocalDateTime firstDateTime,
    final LocalDateTime secondDateTime
  ) {
    return firstDateTime.isBefore(secondDateTime)
      ? firstDateTime
      : secondDateTime;
  }

  private static LocalDateTime capAtTimeInSeconds(
    final LocalDateTime targetDateTime,
    final TemporalSchedule schedule,
    final double limitTimeInSeconds
  ) {
    final LocalDateTime cappedDateTime;
    if (
      Double.isFinite(limitTimeInSeconds) &&
      limitTimeInSeconds < schedule.toTime(targetDateTime)
    ) {
      final LocalDateTime limitDateTime = schedule
        .getStartingDateTime()
        .plusSeconds((long) Math.ceil(limitTimeInSeconds));
      cappedDateTime = earlierOf(limitDateTime, targetDateTime);
    } else {
      cappedDateTime = targetDateTime;
    }
    return cappedDateTime;
  }

  private static LocalDateTime nextFrameTarget(
    final LocalDateTime startingDateTime,
    final LocalDateTime now,
    final TemporalAmount modelTimePerFrame
  ) {
    final LocalDateTime target;
    if (modelTimePerFrame instanceof final Duration duration) {
      final long frameNumber = frameNumberForElapsedSeconds(
        Duration.between(startingDateTime, now).getSeconds(),
        duration.getSeconds()
      );
      target = startingDateTime.plus(duration.multipliedBy(frameNumber));
    } else if (modelTimePerFrame instanceof final Period period) {
      target = nextPeriodFrameTarget(startingDateTime, now, period);
    } else {
      throw new IllegalStateException(
        "Unexpected model time per frame: " + modelTimePerFrame
      );
    }
    return target;
  }

  private static long frameNumberForElapsedSeconds(
    final long elapsedSeconds,
    final long intervalSeconds
  ) {
    return elapsedSeconds < 0 ? 1 : elapsedSeconds / intervalSeconds + 1;
  }

  private static LocalDateTime nextPeriodFrameTarget(
    final LocalDateTime startingDateTime,
    final LocalDateTime now,
    final Period period
  ) {
    long frameNumber = 1;
    if (period.getYears() == 0 && period.getMonths() == 0) {
      frameNumber = frameNumberForElapsedSeconds(
        Duration.between(startingDateTime, now).getSeconds(),
        Duration.ofDays(period.getDays()).getSeconds()
      );
    } else if (period.getYears() == 0 && period.getDays() == 0) {
      final long elapsedMonths =
        (now.getYear() - startingDateTime.getYear()) * 12L +
        (now.getMonthValue() - startingDateTime.getMonthValue());
      frameNumber = Math.max(1, elapsedMonths / period.getMonths());
    }
    while (
      !startingDateTime
        .plus(period.multipliedBy(Math.toIntExact(frameNumber)))
        .isAfter(now)
    ) {
      frameNumber++;
    }
    return startingDateTime.plus(
      period.multipliedBy(Math.toIntExact(frameNumber))
    );
  }

  private enum FrameAdvanceOutcome {
    INTERRUPTED,
    STOP_REACHED,
    PAUSED_MID_FRAME,
    FRAME_FINISHED
  }

  @Value
  private static final class ModelTimePerFrameOption {

    String label;
    TemporalAmount modelTimePerFrame;
  }

  @Value
  private static final class RunLimits {

    static final RunLimits NONE = new RunLimits(
      Schedule.AFTER_SIMULATION,
      Long.MAX_VALUE,
      Schedule.AFTER_SIMULATION,
      Long.MAX_VALUE
    );

    double stopTimeInSeconds;
    long stopSteps;
    double pauseTimeInSeconds;
    long pauseSteps;
  }

  /**
   * Properties shown in the console's Model tab. Exposes GUI settings alongside
   * properties of the current simulation so that the inspector keeps working
   * when restarts build a new simulation object instead of reusing the first
   * one.
   */
  @SuppressWarnings("WeakerAccess")
  public class ModelTabProperties {

    private <T> T propertyOrNull(final Function<Simulation, T> property) {
      return SimulationWithUI.this.simulation != null
        ? property.apply(SimulationWithUI.this.simulation)
        : null;
    }

    /** @return the position of the chosen model time per frame */
    public int getModelTimePerFrameIndex() {
      return SimulationWithUI.this.modelTimePerFrameIndex;
    }

    /**
     * @param modelTimePerFrameIndex the position of the model time per frame to
     *                               use from the next frame onwards
     */
    public void setModelTimePerFrameIndex(final int modelTimePerFrameIndex) {
      checkElementIndex(
        modelTimePerFrameIndex,
        MODEL_TIME_PER_FRAME_OPTIONS.size(),
        "modelTimePerFrameIndex"
      );
      SimulationWithUI.this.modelTimePerFrameIndex = modelTimePerFrameIndex;
    }

    /** @return the labels of the model time per frame choices */
    public Object domModelTimePerFrameIndex() {
      return MODEL_TIME_PER_FRAME_OPTIONS.stream()
        .map(ModelTimePerFrameOption::getLabel)
        .toArray(String[]::new);
    }

    /** @return the label shown for the setting in the console's Model tab */
    public String nameModelTimePerFrameIndex() {
      return "Model time per frame";
    }

    /** @return the current simulation's ID, or {@code null} if there is none */
    public UUID getId() {
      return propertyOrNull(Simulation::getId);
    }

    /**
     * @return the current simulation's temporal schedule, or {@code null} if
     *         there is none
     */
    public TemporalSchedule getTemporalSchedule() {
      return propertyOrNull(Simulation::getTemporalSchedule);
    }

    /**
     * @return the current simulation's final processes, or {@code null} if
     *         there is none
     */
    public List<Steppable> getFinalProcess() {
      return propertyOrNull(Simulation::getFinalProcesses);
    }

    /**
     * @return one {@link ComponentView} per component of the current
     *         simulation, or {@code null} if there is none
     */
    public List<ComponentView> getComponents() {
      return propertyOrNull(ComponentView::of);
    }
  }
}
