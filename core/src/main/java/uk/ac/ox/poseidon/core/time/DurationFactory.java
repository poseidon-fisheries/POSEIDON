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

package uk.ac.ox.poseidon.core.time;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.utils.Preconditions.checkWholeSeconds;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.GlobalLevelFactory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link GlobalLevelFactory} for a fixed {@link Duration}. No separate plain
 * component class here: the produced value is a bare JDK type, with no wrapper
 * to carry documentation. Built via {@link Factories} — {@code duration(...)}
 * or {@code days/hours/minutes/seconds(long)}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class DurationFactory extends GlobalLevelFactory<Duration> {

  private final long days;
  private final long hours;
  private final long minutes;
  private final long seconds;

  /**
   * @param duration the duration to decompose into days/hours/minutes/seconds
   * @throws IllegalArgumentException if it has a fractional second
   */
  DurationFactory(final Duration duration) {
    checkWholeSeconds(duration);
    days = duration.toDaysPart();
    hours = duration.toHoursPart();
    minutes = duration.toMinutesPart();
    seconds = duration.toSecondsPart();
  }

  /**
   * @param iso8601Duration an ISO-8601 duration string (e.g.
   *                        {@code "PT1H30M"}), as accepted by
   *                        {@link Duration#parse}
   * @throws IllegalArgumentException if it has a fractional second
   */
  DurationFactory(final String iso8601Duration) {
    this(Duration.parse(iso8601Duration));
  }

  @Override
  protected Duration newInstance(final Scope scope) {
    return Duration.ofDays(days)
      .plusHours(hours)
      .plusMinutes(minutes)
      .plusSeconds(seconds);
  }
}
