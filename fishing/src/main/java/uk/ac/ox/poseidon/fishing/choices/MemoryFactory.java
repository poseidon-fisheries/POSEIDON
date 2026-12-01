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

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.fishing.vessels.VesselScope;
import uk.ac.ox.poseidon.fishing.vessels.VesselScopeFactory;

/**
 * A {@link VesselScopeFactory} of a plain memory: a function always giving
 * the same entries. Each vessel owns separate entries for each factory
 * object, shared by all its readers and recorders across component rebuilds.
 * Built via {@link Factories#numbersByCell()}.
 * @param <K> the entry key type
 * @param <M> the remembered type
 */
@Getter
@ToString
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class MemoryFactory<K, M>
  extends VesselScopeFactory<
    Reporter<Object, Object, MutableMemoryEntries<K, M>>
  >
  implements
    ReporterFactory<VesselScope, Object, Object, MutableMemoryEntries<K, M>>
{

  @Override
  protected Reporter<Object, Object, MutableMemoryEntries<K, M>> newInstance(
    final VesselScope scope
  ) {
    final MutableMemoryEntries<K, M> contents = new MutableMemoryEntries<>();
    return (_, _) -> contents;
  }
}
