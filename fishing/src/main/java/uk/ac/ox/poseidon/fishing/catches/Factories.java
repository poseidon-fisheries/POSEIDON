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

package uk.ac.ox.poseidon.fishing.catches;

import static uk.ac.ox.poseidon.core.utils.Factories.object;

import uk.ac.ox.poseidon.core.DerivedLevelFactory;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scope;

/**
 * Factories for {@link CatchCategory}s and the {@link CatchCategoriser}s that
 * sort into them.
 */
public final class Factories {

  private Factories() {}

  /**
   * @param code the category's code
   * @return a {@link DerivedLevelFactory} for a {@link CatchCategory}
   * @see CatchCategory
   */
  public static CatchCategoryFactory<Scope> catchCategory(final String code) {
    return catchCategory(object(code));
  }

  /**
   * @param code factory for the category's code
   * @param <S>  the scope in which the code is resolved
   * @return a {@link DerivedLevelFactory} for a {@link CatchCategory}
   * @see CatchCategory
   */
  public static <S extends Scope> CatchCategoryFactory<S> catchCategory(
    final Factory<? super S, ? extends String> code
  ) {
    return new CatchCategoryFactory<>(code);
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.GlobalLevelFactory} for
   *         {@link CatchCategory#UNCATEGORISED}
   * @see CatchCategory
   */
  public static UncategorisedCatchCategoryFactory uncategorisedCatchCategory() {
    return new UncategorisedCatchCategoryFactory();
  }

  /**
   * @param catchCategory the category every bucket gets sorted into
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link UniformCatchCategoriser}
   * @see UniformCatchCategoriser
   */
  public static <S extends Scope> UniformCatchCategoriserFactory<S> uniformCatchCategoriser(
    final Factory<? super S, ? extends CatchCategory> catchCategory
  ) {
    return new UniformCatchCategoriserFactory<>(catchCategory);
  }
}
