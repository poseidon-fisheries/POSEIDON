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

package uk.ac.ox.poseidon.fishing.travel;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.joda.money.BigMoney;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ReporterFactory;

/**
 * An {@link AgentLevelFactory} counterpart of {@link TimeCost}, built via
 * {@link Factories#timeCost(ReporterFactory, ReporterFactory)}. Its cost reads
 * the time an option would take and the hourly cost of the agent it is built
 * for.
 *
 * @param <A> the type of the agents it builds for
 * @param <T> the type of option costed
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TimeCostFactory<A, T> extends AgentLevelFactory<A, TimeCost<T>> {

  private final ReporterFactory<
    ? super A,
    ? super T,
    ? extends Duration
  > travelTime;
  private final ReporterFactory<
    ? super A,
    ? super Void,
    ? extends BigMoney
  > hourlyCost;

  @Override
  protected TimeCost<T> newInstance(final AgentScope<A> scope) {
    return new TimeCost<>(
      contextualised(scope, travelTime),
      toSupplier(contextualised(scope, hourlyCost)),
      scope.getAgentLabel()
    );
  }
}
