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

import com.google.common.collect.ImmutableMap;
import ec.util.MersenneTwisterFast;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;

/**
 * Helpers for obtaining simulation services and selecting an agent's
 * components.
 */
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link SimulationLevelFactory} for the simulation's
   *         {@link TemporalSchedule} viewed as a read-only {@link Clock}
   * @see Clock
   */
  public static ClockFactory clock() {
    return new ClockFactory();
  }

  /**
   * @return a {@link SimulationLevelFactory} for the {@link LocalDateTime}
   *         the simulation's clock starts at
   */
  public static StartingDateTimeFactory startingDateTime() {
    return new StartingDateTimeFactory();
  }

  /**
   * @return a {@link SimulationLevelFactory} for the simulation's
   *         {@link MersenneTwisterFast} random number generator
   * @see MersenneTwisterFast
   */
  public static RandomNumberGeneratorFactory randomNumberGenerator() {
    return new RandomNumberGeneratorFactory();
  }

  /**
   * @return a {@link SimulationLevelFactory} for the {@link UUID}
   *         identifying the simulation run
   */
  public static RunIdFactory runId() {
    return new RunIdFactory();
  }

  /**
   * @return a {@link SimulationLevelFactory} for the
   *         simulation's {@link EventManager}, as an {@link EventPublisher}
   * @see EventPublisher
   */
  public static EventPublisherFactory eventPublisher() {
    return new EventPublisherFactory();
  }

  /**
   * @param attribute the attribute whose value chooses an entry
   * @param entries   the sources for the listed values
   * @param <A>       the type of agent selecting a component
   * @param <C>       the type of component selected
   * @return a selector over the given entries
   * @throws IllegalArgumentException if a value is listed twice
   * @see ComponentSelector
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static <A, C> ComponentSelector<A, C> selectedBy(
    final String attribute,
    final Map.Entry<
      String,
      ? extends ComponentSource<? super AgentScope<A>, ? extends C>
    >... entries
  ) {
    return selectedBy(attribute, Arrays.asList(entries));
  }

  /**
   * @param attribute the attribute whose value chooses an entry
   * @param entries   the sources for the listed values
   * @param <A>       the type of agent selecting a component
   * @param <C>       the type of component selected
   * @return a selector over the given entries
   * @throws IllegalArgumentException if a value is listed twice
   * @see ComponentSelector
   */
  public static <A, C> ComponentSelector<A, C> selectedBy(
    final String attribute,
    final Iterable<
      ? extends Map.Entry<
        String,
        ? extends ComponentSource<? super AgentScope<A>, ? extends C>
      >
    > entries
  ) {
    return new ComponentSelector<>(attribute, ImmutableMap.copyOf(entries));
  }
}
