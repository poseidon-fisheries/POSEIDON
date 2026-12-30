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

package uk.ac.ox.poseidon.core.schedule;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map.Entry;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.engine.Steppable;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SchedulingFactory;
import uk.ac.ox.poseidon.core.SchedulingScope;
import uk.ac.ox.poseidon.core.SimulationScope;

/**
 * A {@link SchedulingFactory} that schedules each resolved steppable to
 * run once at its own date-time, via
 * {@link TemporalSchedule#scheduleByDateTime}, and returns those same dated
 * steppables. Steppables dated before or at the simulation's start all run at
 * the start, in date order, so those dated at the start run last. No separate
 * plain component class here: scheduling is a side effect of building the
 * factory, not a distinct behaviour class. Built via
 * {@link Factories#scheduledByDateTime(Factory)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class ScheduledByDateTimeFactory<P extends Steppable> extends SchedulingFactory<
  List<Entry<LocalDateTime, P>>
> {

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends List<Entry<LocalDateTime, P>>
  > steppablesByDateTime;

  @Override
  protected List<Entry<LocalDateTime, P>> newInstance(
    final SchedulingScope scope
  ) {
    final List<Entry<LocalDateTime, P>> steppables = resolve(
      steppablesByDateTime,
      scope
    ).get();
    scope.getSchedule().scheduleByDateTime(steppables);
    return steppables;
  }
}
