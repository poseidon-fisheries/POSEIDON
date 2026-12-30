/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.biology.species;

import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import com.google.common.collect.ImmutableSet;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * A {@link DerivedLevelFactory} that filters a resolved list of species down
 * to the ones whose code appears in a resolved list of codes. There's no
 * separate plain component class here: the produced {@link List} is returned
 * as-is, with no wrapper type to carry documentation, so this factory carries
 * the behaviour doc directly. Built via
 * {@link Factories Factories.speciesByCode(...)} in this package.
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class SpeciesByCodeFactory<S extends Scope> extends DerivedLevelFactory<
  S,
  List<? extends Species>
> {

  private final Factory<
    ? super S,
    ? extends List<? extends String>
  > speciesCodes;
  private final Factory<
    ? super S,
    ? extends List<? extends Species>
  > speciesList;

  @Override
  protected List<? extends Species> newInstance(final S scope) {
    final ImmutableSet<String> speciesCodes = ImmutableSet.copyOf(
      resolve(this.speciesCodes, scope).get()
    );
    return resolve(speciesList, scope)
      .get()
      .stream()
      .filter(s -> speciesCodes.contains(s.getCode()))
      .toList();
  }
}
