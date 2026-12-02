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

package uk.ac.ox.poseidon.fishing.choices;

import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidContextConversions.toFunction;

import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.core.events.HasDateTime;

/**
 * A {@link DerivedLevelFactory} counterpart of {@link EventRecorder}, built
 * via {@link Factories Factories.fishingActionRecorder(...)/Factories.fishingTripEndRecorder(...)}.
 * @param <S> the scope type
 * @param <E> the event type
 * @param <K> the entry key type
 * @param <T> the observation type
 * @param <M> the remembered type
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class EventRecorderFactory<
  S extends Scope,
  E extends HasDateTime,
  K,
  T,
  M
> extends DerivedLevelFactory<S, EventRecorder<E, K, T, M>> {

  private final String eventClass;
  private final ReporterFactory<
    ? super S,
    ? super Void,
    ? super E,
    ? extends Optional<K>
  > key;
  private final ReporterFactory<
    ? super S,
    ? super Void,
    ? super E,
    ? extends T
  > observation;
  private final Factory<
    ? super S,
    ? extends Reporter<
      ? super E,
      ? super Void,
      ? extends MutableMemoryEntries<K, M>
    >
  > memory;
  private final Factory<
    ? super S,
    ? extends UpdateRule<? super T, M>
  > updateRule;

  @Override
  @SuppressWarnings("unchecked")
  protected EventRecorder<E, K, T, M> newInstance(final S scope) {
    final Class<E> eventClass;
    try {
      eventClass = (Class<E>) Class.forName(this.eventClass).asSubclass(
        HasDateTime.class
      );
    } catch (final ClassNotFoundException e) {
      throw new IllegalArgumentException(
        "Unknown event class: " + this.eventClass,
        e
      );
    }
    return new EventRecorder<>(
      eventClass,
      toFunction(resolve(key, scope).get()),
      toFunction(resolve(observation, scope).get()),
      resolve(memory, scope).get(),
      resolve(updateRule, scope).get()
    );
  }
}
