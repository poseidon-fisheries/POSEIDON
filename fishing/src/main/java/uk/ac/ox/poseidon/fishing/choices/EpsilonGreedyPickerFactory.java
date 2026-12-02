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

package uk.ac.ox.poseidon.fishing.choices;

import static uk.ac.ox.poseidon.core.Scope.resolve;

import ec.util.MersenneTwisterFast;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponentScope;
import uk.ac.ox.poseidon.fishing.vessels.VesselComponentScopeFactory;

/**
 * A {@link VesselComponentScopeFactory} counterpart of {@link EpsilonGreedyPicker},
 * built via {@link Factories#epsilonGreedyPicker}.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class EpsilonGreedyPickerFactory<O>
  extends VesselComponentScopeFactory<Reporter<Vessel, Object, Optional<O>>>
  implements ReporterFactory<VesselComponentScope, Vessel, Object, Optional<O>>
{

  private final ReporterFactory<
    ? super VesselComponentScope,
    ? super Vessel,
    ? super Void,
    Double
  > epsilon;
  private final ReporterFactory<
    ? super VesselComponentScope,
    ? super Vessel,
    ? super Void,
    ? extends Optional<O>
  > explorer;
  private final ReporterFactory<
    ? super VesselComponentScope,
    ? super Vessel,
    ? super Void,
    ? extends Optional<O>
  > exploiter;
  private final Factory<
    ? super VesselComponentScope,
    ? extends MersenneTwisterFast
  > rng;

  /**
   * @return an {@link EpsilonGreedyPicker} of destinations over the resolved
   *         explorer and exploiter
   */
  @Override
  protected Reporter<Vessel, Object, Optional<O>> newInstance(
    final VesselComponentScope scope
  ) {
    return new EpsilonGreedyPicker<>(
      resolve(epsilon, scope).get(),
      resolve(explorer, scope).get(),
      resolve(exploiter, scope).get(),
      resolve(rng, scope).get()
    );
  }
}
