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

package uk.ac.ox.poseidon.core.schedule;

import static java.util.Map.Entry.comparingByKey;
import static java.util.stream.Collectors.*;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import com.google.common.collect.Streams;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAmount;
import java.time.temporal.TemporalUnit;
import java.util.*;
import java.util.Map.Entry;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Value;
import sim.engine.*;
import uk.ac.ox.poseidon.core.Clock;

/**
 * MASON's {@link Schedule}, extended to let callers schedule {@link Steppable}s
 * by {@link LocalDateTime}/{@link Temporal} and {@link TemporalAmount}
 * intervals instead of raw {@code double} simulation time — converting to and
 * from MASON's internal time via the seconds elapsed since
 * {@link #startingDateTime}. Owned by
 * {@link uk.ac.ox.poseidon.core.Simulation}; the {@code schedule*} factories in
 * this package are the usual way scenario-built components get onto it.
 * <p>
 * The schedule follows seven rules:
 * <ol>
 * <li><b>The clock reads how far the schedule has run</b> ({@link #getTime()},
 * {@link #now()}): during an event, that event's time; between calls,
 * where the last {@link #stepUntil} stopped; before the first step, the
 * start.</li>
 * <li><b>{@link #stepUntil stepUntil(t)} runs every event dated before
 * {@code t}</b>; events dated {@code t} run in the next call. {@link #stepFor
 * stepFor(d)} is {@code stepUntil(clock + d)}.</li>
 * <li><b>Nothing can be scheduled before the clock</b>: trying throws
 * {@link IllegalArgumentException}. Relative times count from the clock, for
 * MASON's relative methods ({@code scheduleOnce(Steppable)}'s "+1",
 * {@code scheduleOnceIn}, {@code scheduleRepeating(Steppable, ...)}) as for
 * this class's.</li>
 * <li><b>An event scheduled for the current time runs after the event that
 * scheduled it, at the same time</b>, as in MASON. Between calls, an event
 * scheduled at the clock joins the events already queued there, ordered with
 * them by its ordering.</li>
 * <li><b>Date-times and durations are whole seconds</b>: the starting
 * date-time and every {@link Temporal} or {@link Duration} given to the
 * schedule must have no fractional second, or {@link IllegalArgumentException}
 * is thrown. MASON's own time is not so restricted: converting it to a
 * date-time floors fractions of a second, and a date-time in the clock's
 * current second means now. (MASON places an event scheduled for the current
 * time a fraction of a second after it, so the clock can be just past the
 * second {@link #now()} shows.)</li>
 * <li><b>One advance at a time</b>: {@link #stepUntil}, {@link #stepFor} and
 * {@link #step} are synchronised on the schedule, and advancing from inside an
 * event throws {@link IllegalStateException}.</li>
 * <li><b>A finished schedule cannot be advanced</b>: {@link #stepUntil} and
 * {@link #stepFor} throw {@link IllegalStateException}, also when the schedule
 * is killed during the advance, while {@link #step} returns {@code false}, as
 * in MASON. Either way, the clock stays where the last step left it.</li>
 * </ol>
 * Events with the same time and ordering run in random order (MASON's
 * shuffling). Callers needing an order use distinct orderings or a
 * {@link Sequence}.
 * <p>
 * MASON's own time, the time of the last event that ran, stays internal: it can
 * be earlier than the clock between calls. Code in this class reads the clock
 * through {@link #getTime()}, never through MASON's {@code time} field.
 * {@link #merge} is not supported.
 */
@SuppressWarnings("rawtypes")
@SuppressFBWarnings(
  value = "USO_UNSAFE_OBJECT_SYNCHRONIZATION",
  justification = "Synchronises on MASON's own Schedule.lock on purpose: MASON's scheduling " +
    "methods take the same lock, which keeps the clock and the queue consistent with them."
)
@Getter
public class TemporalSchedule extends Schedule implements Clock {

  /** The timestamp label used for times before the starting date-time. */
  public static final String BEFORE_SIMULATION_STRING = "At Start";
  /** The timestamp label used for events after the simulation has ended. */
  public static final String AFTER_SIMULATION_STRING = "At End";
  /** The schedule ordering used when none is specified. */
  public static final int DEFAULT_ORDERING = 0;
  private static final System.Logger logger = System.getLogger(
    TemporalSchedule.class.getName()
  );

  private final LocalDateTime startingDateTime;
  // The last time converted by toDateTime, which is called with the same time
  // many times in a step: converting it is costly, its result never changes.
  private transient Conversion lastConversion;

  // Where the last stepUntil stopped: the clock between calls. Guarded by lock.
  @Getter(AccessLevel.NONE)
  private double boundary = EPOCH;

  // Whether step() is running events, to refuse advancing from inside one.
  // Guarded by this.
  @Getter(AccessLevel.NONE)
  private transient boolean running;

  /**
   * @param startingDateTime the date-time of the start of the simulation
   * @throws IllegalArgumentException if it has a fractional second
   */
  public TemporalSchedule(final LocalDateTime startingDateTime) {
    this.startingDateTime = checkWholeSeconds(startingDateTime);
  }

  /**
   * @return the clock, in seconds since {@link #startingDateTime}: the time of
   *         the event being run; otherwise where the last {@link #stepUntil}
   *         stopped, or 0 before the first step; once MASON has run out of
   *         events, the time of the last event that ran
   */
  @Override
  public double getTime() {
    synchronized (lock) {
      return Double.isFinite(time) ? Math.max(time, boundary) : boundary;
    }
  }

  /**
   * @return the clock as a {@link LocalDateTime}; it never throws, as the clock
   *         stops at its last time however the run ends
   */
  @Override
  public LocalDateTime now() {
    return toDateTime(getTime());
  }

  /**
   * @return the clock as a human-readable timestamp
   */
  public String getTimestamp() {
    return getTimestamp(
      getTime(),
      BEFORE_SIMULATION_STRING,
      AFTER_SIMULATION_STRING
    );
  }

  @Override
  public String getTimestamp(
    final double time,
    final String beforeSimulationString,
    final String afterSimulationString
  ) {
    final String timestamp;
    if (time < EPOCH) {
      timestamp = beforeSimulationString;
    } else if (time >= Double.POSITIVE_INFINITY) {
      timestamp = afterSimulationString;
    } else {
      final LocalDateTime dateTime = toDateTime(time);
      timestamp =
        dateTime.toLocalDate().toString() +
        ' ' +
        dateTime.toLocalTime().toString();
    }
    return timestamp;
  }

  /**
   * @param delta the amount of time from the clock to schedule the event at,
   *              with no fractional second
   * @param event the event to schedule
   * @return whether the event was successfully scheduled
   * @throws IllegalArgumentException if {@code delta} has a fractional second
   */
  @SuppressWarnings("unused")
  public boolean scheduleOnceIn(final Duration delta, final Steppable event) {
    return scheduleOnceIn(checkWholeSeconds(delta).getSeconds(), event);
  }

  /**
   * @param delta    the amount of time from the clock to schedule the event at,
   *                 with no fractional second
   * @param event    the event to schedule
   * @param ordering the schedule ordering to use
   * @return whether the event was successfully scheduled
   * @throws IllegalArgumentException if {@code delta} has a fractional second
   */
  @SuppressWarnings({ "unused", "UnusedReturnValue" })
  public boolean scheduleOnceIn(
    final Duration delta,
    final Steppable event,
    final int ordering
  ) {
    return scheduleOnceIn(
      checkWholeSeconds(delta).getSeconds(),
      event,
      ordering
    );
  }

  /**
   * @param dateTime the date-time to schedule the event at
   * @param event    the event to schedule
   * @return whether the event was successfully scheduled
   */
  @SuppressWarnings({ "unused", "UnusedReturnValue" })
  public boolean scheduleOnce(final Temporal dateTime, final Steppable event) {
    synchronized (lock) {
      return scheduleOnce(schedulingTime(dateTime), event);
    }
  }

  /**
   * Converts a Java {@link Temporal} (most likely a {@link LocalDateTime}) to
   * internal MASON schedule time by calculating the interval in seconds between
   * that object and the starting date-time of the simulation.
   *
   * @param dateTime the {@link Temporal} object to convert, with no fractional
   *                 second.
   * @return the internal MASON schedule time corresponding to {@code dateTime}.
   * @throws IllegalArgumentException if {@code dateTime} has a fractional
   *                                  second
   */
  @SuppressWarnings("WeakerAccess")
  public double toTime(final Temporal dateTime) {
    return checkWholeSeconds(
      Duration.between(startingDateTime, dateTime)
    ).getSeconds();
  }

  /**
   * @return the MASON time to schedule or step to for {@code dateTime}: its
   *         whole second, from {@link #toTime}, which rejects a fractional
   *         one, or the clock itself if that
   *         second is the clock's current second, since a date-time in the
   *         current second means now
   */
  private double schedulingTime(final Temporal dateTime) {
    synchronized (lock) {
      final double time = toTime(dateTime);
      final double clock = getTime();
      return time < clock && time == Math.floor(clock) ? clock : time;
    }
  }

  /**
   * @param time internal MASON schedule time, as seconds elapsed since
   *             {@link #startingDateTime}
   * @return the {@link LocalDateTime} corresponding to {@code time}, with
   *         fractions of a second floored
   */
  @SuppressWarnings("WeakerAccess")
  public LocalDateTime toDateTime(final double time) {
    final long seconds = (long) Math.floor(time);
    final Conversion conversion = lastConversion;
    final LocalDateTime dateTime;
    if (conversion != null && conversion.getSeconds() == seconds) {
      dateTime = conversion.getDateTime();
    } else {
      dateTime = startingDateTime.plusSeconds(seconds);
      lastConversion = new Conversion(seconds, dateTime);
    }
    return dateTime;
  }

  @Value
  private static final class Conversion {

    long seconds;
    LocalDateTime dateTime;
  }

  /**
   * @param dateTime the date-time to schedule the event at
   * @param ordering the schedule ordering to use
   * @param event    the event to schedule
   * @return whether the event was successfully scheduled
   */
  @SuppressWarnings("WeakerAccess")
  public boolean scheduleOnce(
    final Temporal dateTime,
    final int ordering,
    final Steppable event
  ) {
    synchronized (lock) {
      return scheduleOnce(schedulingTime(dateTime), ordering, event);
    }
  }

  /**
   * Schedules a collection of steppable entries at specified date-times.
   * Entries dated up to and including the clock are due: they are scheduled at
   * the clock as one event, which runs them in date order, the latest last.
   * Later entries are scheduled at their respective date-times. Entries with the
   * same date-time run in their given order.
   *
   * @param steppablesByDateTime a collection of entries mapping
   *                             {@link LocalDateTime} to {@link Steppable}.
   *                             Each entry specifies a steppable and the
   *                             date-time at which it should be scheduled.
   * @throws IllegalArgumentException if any date-time has a fractional second,
   *                                  even one dated before the clock
   */
  public void scheduleByDateTime(
    final Collection<
      ? extends Entry<LocalDateTime, ? extends Steppable>
    > steppablesByDateTime
  ) {
    final LocalDateTime clock = now();
    final Map<
      Boolean,
      List<Entry<LocalDateTime, Sequence>>
    > entriesByWhetherDue = steppablesByDateTime
      .stream()
      .collect(
        groupingBy(
          entry -> checkWholeSeconds(entry.getKey()),
          mapping(Entry::getValue, collectingAndThen(toList(), Sequence::new))
        )
      )
      .entrySet()
      .stream()
      .collect(groupingBy(entry -> !entry.getKey().isAfter(clock)));

    // Schedule the due entries as one event, at the clock: as separate events
    // at the same time, they would run in random order
    Optional.ofNullable(entriesByWhetherDue.get(true))
      .map(dueEntries ->
        dueEntries
          .stream()
          .sorted(comparingByKey())
          .map(Entry::getValue)
          .collect(collectingAndThen(toList(), Sequence::new))
      )
      .ifPresent(sequence -> scheduleOnce(now(), sequence));

    // Schedule the later entries at their respective date-times
    Optional.ofNullable(entriesByWhetherDue.get(false)).ifPresent(
      laterEntries ->
        laterEntries.forEach(entry ->
          scheduleOnce(entry.getKey(), entry.getValue())
        )
    );
  }

  /**
   * @param event    the event to schedule repeatedly
   * @param interval the recurring interval, also used to compute the first
   *                 firing (the clock plus this interval)
   * @return the {@link TemporalRepeat} handle, or {@code null} if scheduling
   *         failed
   */
  @SuppressWarnings("unused")
  public TemporalRepeat scheduleRepeating(
    final Steppable event,
    final TemporalAmount interval
  ) {
    return this.scheduleRepeating(now().plus(interval), 0, event, interval);
  }

  /**
   * @param event    the event to schedule repeatedly
   * @param ordering the schedule ordering to use
   * @param interval the recurring interval, also used to compute the first
   *                 firing (the clock plus this interval)
   * @return the {@link TemporalRepeat} handle, or {@code null} if scheduling
   *         failed
   */
  @SuppressWarnings("unused")
  public TemporalRepeat scheduleRepeating(
    final Steppable event,
    final int ordering,
    final TemporalAmount interval
  ) {
    return scheduleRepeating(now().plus(interval), ordering, event, interval);
  }

  /**
   * @param dateTime the date-time of the first firing
   * @param event    the event to schedule repeatedly
   * @param interval the recurring interval
   * @return the {@link TemporalRepeat} handle, or {@code null} if scheduling
   *         failed
   */
  @SuppressWarnings("unused")
  public TemporalRepeat scheduleRepeating(
    final Temporal dateTime,
    final Steppable event,
    final TemporalAmount interval
  ) {
    return this.scheduleRepeating(dateTime, 0, event, interval);
  }

  /**
   * @param dateTime the date-time of the first firing
   * @param ordering the schedule ordering to use
   * @param event    the event to schedule repeatedly
   * @param interval the recurring interval, a {@link Period} or a
   *                 {@link Duration}
   * @return the {@link TemporalRepeat} handle, or {@code null} if scheduling
   *         failed
   * @throws IllegalArgumentException if {@code interval} is neither a
   *                                  {@link Period} nor a {@link Duration}, or
   *                                  does not move time forward
   */
  public TemporalRepeat scheduleRepeating(
    final Temporal dateTime,
    final int ordering,
    final Steppable event,
    final TemporalAmount interval
  ) {
    final TemporalRepeat r = new TemporalRepeat(event, ordering, interval);
    return scheduleOnce(dateTime, ordering, r) ? r : null;
  }

  /**
   * Steps until the clock plus {@code temporalAmount}:
   * {@code stepUntil(clock + temporalAmount)}, with the clock read and the
   * advance made as one operation.
   *
   * @param simState       the simulation to step
   * @param temporalAmount the amount of time to advance by
   * @throws IllegalStateException as {@link #stepUntil}, or if MASON has run
   *                               out of events
   */
  public synchronized void stepFor(
    final SimState simState,
    final TemporalAmount temporalAmount
  ) {
    this.stepUntil(simState, now().plus(temporalAmount));
  }

  /**
   * Runs every event dated before {@code dateTime}, in time and ordering order,
   * then leaves the clock at {@code dateTime}: events dated {@code dateTime}
   * run in the next call. If {@code dateTime} is in the clock's current second,
   * nothing runs.
   *
   * @param simState the simulation to step
   * @param dateTime the date-time to step until, excluded
   * @throws IllegalArgumentException if {@code dateTime} is before the clock
   * @throws IllegalStateException    if the schedule is finished or is killed
   *                                  during the advance, or if called from
   *                                  inside an event
   */
  public synchronized void stepUntil(
    final SimState simState,
    final LocalDateTime dateTime
  ) {
    checkNotRunningEvents();
    final double target;
    synchronized (lock) {
      target = schedulingTime(dateTime);
      if (target < getTime()) {
        throw new IllegalArgumentException(
          "Cannot step until " +
            dateTime +
            ", before the clock (" +
            getTimestamp() +
            ")."
        );
      }
    }
    while (hasEventBefore(target)) {
      checkpoint();
      step(simState);
    }
  }

  /**
   * @return whether an event is queued before {@code target}; when none is,
   *         the boundary moves to {@code target}, in the same locked block as
   *         the look at the queue, so that no event can be queued before the
   *         target in between
   * @throws IllegalStateException if the schedule is finished
   */
  private boolean hasEventBefore(final double target) {
    synchronized (lock) {
      if (sealed) {
        throw new IllegalStateException("The schedule is finished.");
      }
      final boolean hasEvent =
        !queue.isEmpty() && ((Key) queue.getMinKey()).getTime() < target;
      if (!hasEvent) {
        boundary = target;
      }
      return hasEvent;
    }
  }

  /**
   * Does nothing. Called by {@link #stepUntil} between looking at the queue and
   * stepping, so that tests can pause an advance there.
   */
  void checkpoint() {}

  /**
   * Runs the events at the earliest queued time, as MASON's
   * {@link Schedule#step} does.
   *
   * @return {@code false}, without moving the clock, if the schedule is
   *         finished; otherwise as MASON's {@link Schedule#step}
   * @throws IllegalStateException if called from inside an event
   */
  @Override
  public synchronized boolean step(final SimState simState) {
    checkNotRunningEvents();
    final boolean isSealed;
    synchronized (lock) {
      isSealed = sealed;
    }
    return !isSealed && runningStep(simState);
  }

  private boolean runningStep(final SimState simState) {
    running = true;
    try {
      final double last = getTime();
      final boolean stepped = super.step(simState);
      synchronized (lock) {
        if (!Double.isFinite(time)) {
          // MASON has run out of events: the clock stays where it was
          boundary = last;
        }
      }
      return stepped;
    } finally {
      running = false;
    }
  }

  private void checkNotRunningEvents() {
    if (running) {
      throw new IllegalStateException(
        "Cannot advance the schedule from inside an event."
      );
    }
  }

  /**
   * Refuses a time before the clock: MASON only refuses times before its own
   * time, the time of the last event that ran, which can be earlier than the
   * clock between calls.
   */
  @Override
  protected boolean _scheduleOnce(final Key key, final Steppable event) {
    synchronized (lock) {
      if (key.getTime() < boundary) {
        throw new IllegalArgumentException(
          "Cannot schedule an event at time " +
            key.getTime() +
            ", before the clock (" +
            boundary +
            ")."
        );
      }
      return super._scheduleOnce(key, event);
    }
  }

  // MASON's relative scheduling methods count from MASON's own time, which can
  // be earlier than the clock between calls: these count from the clock.

  @Override
  public boolean scheduleOnce(final Steppable event) {
    return scheduleOnceIn(1.0, event, DEFAULT_ORDERING);
  }

  @Override
  public boolean scheduleOnce(final Steppable event, final int ordering) {
    return scheduleOnceIn(1.0, event, ordering);
  }

  @Override
  public boolean scheduleOnceIn(final double delta, final Steppable event) {
    return scheduleOnceIn(delta, event, DEFAULT_ORDERING);
  }

  @Override
  public boolean scheduleOnceIn(
    final double delta,
    final Steppable event,
    final int ordering
  ) {
    synchronized (lock) {
      return scheduleOnce(getTime() + delta, ordering, event);
    }
  }

  @Override
  public IterativeRepeat scheduleRepeating(final Steppable event) {
    return scheduleRepeating(event, DEFAULT_ORDERING, 1.0);
  }

  @Override
  public IterativeRepeat scheduleRepeating(
    final Steppable event,
    final double interval
  ) {
    return scheduleRepeating(event, DEFAULT_ORDERING, interval);
  }

  @Override
  public IterativeRepeat scheduleRepeating(
    final Steppable event,
    final int ordering,
    final double interval
  ) {
    synchronized (lock) {
      return scheduleRepeating(getTime() + interval, ordering, event, interval);
    }
  }

  /** Also puts the clock back to the start. */
  @Override
  public void reset() {
    synchronized (lock) {
      super.reset();
      boundary = EPOCH;
    }
  }

  /**
   * Not supported: MASON's merge also refuses events at the clock, which this
   * schedule's rules allow.
   *
   * @throws UnsupportedOperationException always
   */
  @Override
  public void merge(final Schedule other) {
    throw new UnsupportedOperationException(
      "TemporalSchedule does not support merging."
    );
  }

  @Override
  public String toString() {
    return "TemporalSchedule[" + getTimestamp() + "]";
  }

  /**
   * Refuses a repeat interval that does not move time forward: zero, which
   * would fire forever within the same second, or with a negative part, whose
   * firings would be refused as past.
   */
  private static void checkMovesTimeForward(final TemporalAmount interval) {
    final List<TemporalUnit> units = interval.getUnits();
    if (
      !units.stream().allMatch(unit -> interval.get(unit) >= 0) ||
      units.stream().noneMatch(unit -> interval.get(unit) > 0)
    ) {
      throw new IllegalArgumentException(
        "A repeat's interval must move time forward, not " + interval + "."
      );
    }
  }

  /**
   * A {@link Repeat} anchored to its first firing: its n-th firing after the
   * first is the first plus n times {@link #interval}, never the previous
   * firing plus the interval. So calendar clamping does not accumulate. Monthly
   * from 31 January, it fires on 31 January, 28 February, 31 March, 30 April,
   * and so on.
   */
  public class TemporalRepeat extends Repeat {

    private final TemporalAmount interval;
    // The anchor of the later firings, set at the first firing.
    private LocalDateTime firstFiring;
    // The number of firings computed from the anchor so far.
    private long firingsAfterTheFirst;

    /**
     * @throws IllegalArgumentException if {@code interval} is neither a
     *                                  {@link Period} nor a {@link Duration},
     *                                  the amounts that can be multiplied, does
     *                                  not move time forward, or is a
     *                                  {@link Duration} with a fractional second
     */
    TemporalRepeat(
      final Steppable event,
      final int ordering,
      final TemporalAmount interval
    ) {
      super(event, ordering);
      if (!(interval instanceof Period) && !(interval instanceof Duration)) {
        throw new IllegalArgumentException(
          "A repeat's interval must be a Period or a Duration, not " +
            interval +
            "."
        );
      }
      checkMovesTimeForward(interval);
      if (interval instanceof final Duration duration) {
        checkWholeSeconds(duration);
      }
      this.interval = interval;
    }

    @Override
    protected double getNextTime(
      final SimState simState,
      final double currentTime
    ) {
      if (firstFiring == null) {
        firstFiring = toDateTime(currentTime);
      }
      firingsAfterTheFirst++;
      return schedulingTime(
        firstFiring.plus(intervalTimes(firingsAfterTheFirst))
      );
    }

    private TemporalAmount intervalTimes(final long n) {
      return switch (interval) {
        case final Period period -> period.multipliedBy(Math.toIntExact(n));
        case final Duration duration -> duration.multipliedBy(n);
        default -> throw new IllegalStateException(
          "Unexpected interval: " + interval
        );
      };
    }
  }

  /**
   * A single pending entry of {@link #asMap()}: the event it runs, the date-time
   * and ordering the schedule holds it at, and — for a step of a
   * {@link Sequence} — its position within that sequence.
   */
  @Value
  static class ScheduledEntry {

    LocalDateTime dateTime;
    int ordering;
    int sequence;
    Object steppable;
  }

  /**
   * This is a very ugly method meant to package the schedule in a slightly more
   * easily interpretable way for human _debugging_ and should not under any
   * circumstances be used in actual simulation code. -- NP 2026-02-03.
   */
  List<ScheduledEntry> asMap() {
    final Comparable[] keys = queue.getKeys();
    final Object[] objects = queue.getObjects();
    return IntStream.range(0, this.queue.size())
      .mapToObj(i -> {
        final Schedule.Key key = (Key) keys[i];
        final LocalDateTime dateTime = toDateTime(key.getTime());
        final int ordering = key.getOrdering();
        final Object obj = objects[i];
        return switch (obj) {
          case final Sequence s -> Streams.mapWithIndex(
            sequenceSteps(s).stream(),
            (from, index) ->
              new ScheduledEntry(dateTime, ordering, (int) index, from)
          );
          default -> Stream.of(new ScheduledEntry(dateTime, ordering, 0, obj));
        };
      })
      .flatMap(x -> x)
      .sorted((o1, o2) ->
        Comparator.comparing(ScheduledEntry::getDateTime)
          .thenComparingInt(ScheduledEntry::getOrdering)
          .thenComparingInt(ScheduledEntry::getSequence)
          .compare(o1, o2)
      )
      .toList();
  }

  static List<Object> sequenceSteps(final Sequence sequence) {
    Object steps;
    try {
      final var field = Sequence.class.getDeclaredField("steps");
      field.setAccessible(true);
      steps = field.get(sequence);
    } catch (final ReflectiveOperationException | SecurityException e) {
      steps = sequence;
    }
    return steps instanceof final Object[] array
      ? Arrays.stream(array).toList()
      : List.of(steps);
  }
}
