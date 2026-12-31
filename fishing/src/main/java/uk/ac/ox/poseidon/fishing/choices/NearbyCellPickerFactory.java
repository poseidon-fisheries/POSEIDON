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

import static java.lang.Math.max;
import static lombok.AccessLevel.PACKAGE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.functions.VoidInputFunctions.toSupplier;

import ec.util.MersenneTwisterFast;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.util.Double2D;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.Scope;
import uk.ac.ox.poseidon.geography.Located;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.routes.RouteFinder;

/**
 * An {@link AgentLevelFactory} counterpart of {@link NearbyCellPicker}, built
 * via {@link Factories#nearbyCellPicker}.
 *
 * @param <A> the type of the agents it builds for
 */
@Getter
@ToString
@AllArgsConstructor(access = PACKAGE)
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class NearbyCellPickerFactory<A extends Located> extends AgentLevelFactory<
  A,
  Picker<Cell>
> {

  private final Factory<
    ? super AgentScope<A>,
    ? extends RouteFinder
  > routeFinder;
  private final ReporterFactory<
    ? super A,
    ? super Cell,
    Boolean
  > cellEligibilityCriterion;
  private final ReporterFactory<
    ? super A,
    ? super Void,
    Integer
  > searchRadiusSupplier;
  /**
   * Maximum additional radius in cells. When absent, widening has no bound
   * and the picker can search to the grid's edge. A scenario can set a bound
   * to limit the work of finding an eligible cell on a large grid.
   */
  private final ReporterFactory<
    ? super A,
    ? super Void,
    Integer
  > maximumWidening;
  /**
   * Picks the cell whose centre the search starts around. When absent, or when
   * it gives nothing, the search starts around the agent's current position.
   */
  private final Factory<
    ? super AgentScope<A>,
    ? extends Picker<Cell>
  > searchCentrePicker;
  private final Factory<
    ? super AgentScope<A>,
    ? extends MersenneTwisterFast
  > rng;

  @Override
  protected Picker<Cell> newInstance(final AgentScope<A> scope) {
    final var resolvedRouteFinder = resolve(routeFinder, scope).get();
    return new NearbyCellPicker(
      toSupplier(contextualised(scope, new LocatedPointFactory())),
      resolvedRouteFinder,
      contextualised(scope, cellEligibilityCriterion),
      toSupplier(contextualised(scope, searchRadiusSupplier)),
      maximumWidening == null
        ? () -> {
            final var modelGrid = resolvedRouteFinder.getModelGrid();
            return max(modelGrid.getGridWidth(), modelGrid.getGridHeight());
          }
        : toSupplier(contextualised(scope, maximumWidening)),
      searchCentrePicker == null
        ? null
        : resolve(searchCentrePicker, scope).get(),
      resolve(rng, scope).get()
    );
  }

  @Getter
  @ToString
  @NoArgsConstructor(access = PACKAGE)
  @EqualsAndHashCode(callSuper = true)
  @SuperBuilder(toBuilder = true)
  static final class LocatedPointFactory
    extends ReporterFactory<Located, Object, Double2D>
  {

    private static final Reporter<Located, Object, Double2D> LOCATED_POINT = (
      thing,
      _
    ) -> thing.getPoint();

    @Override
    protected Reporter<Located, Object, Double2D> newInstance(
      final Scope scope
    ) {
      return LOCATED_POINT;
    }
  }
}
