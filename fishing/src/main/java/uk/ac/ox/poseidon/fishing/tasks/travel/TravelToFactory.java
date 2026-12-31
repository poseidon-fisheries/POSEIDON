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

package uk.ac.ox.poseidon.fishing.tasks.travel;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventPublisher;
import uk.ac.ox.poseidon.fishing.tasks.TaskFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.fishing.vessels.tanks.FuelTank;
import uk.ac.ox.poseidon.geography.Destination;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * An {@link uk.ac.ox.poseidon.core.AgentLevelFactory} counterpart of
 * {@link TravelTo}, built via {@link Factories#travelTo}.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class TravelToFactory extends TaskFactory<TravelTo> {

  private final ReporterFactory<
    ? super Vessel,
    ? super Void,
    ? extends Destination
  > destination;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends Engine
  > engine;
  private final ComponentSource<
    ? super AgentScope<Vessel>,
    ? extends FuelTank
  > fuelTank;
  private final Factory<
    ? super AgentScope<Vessel>,
    ? extends RouteFinder
  > routeFinder;
  private final ReporterFactory<
    ? super Vessel,
    ? super Void,
    EventPublisher
  > eventPublisher;

  private final @NonNull Factory<
    ? super SimulationScope,
    ? extends Clock
  > clock;

  @Override
  protected TravelTo newInstance(final AgentScope<Vessel> scope) {
    return new TravelTo(
      resolve(destination, scope).get(),
      resolve(engine, scope),
      resolve(fuelTank, scope),
      resolve(routeFinder, scope).get(),
      resolve(eventPublisher, scope).get(),
      resolve(clock, scope).get()
    );
  }
}
