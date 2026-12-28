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

package uk.ac.ox.poseidon.gui.portrayals;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.awt.Color.LIGHT_GRAY;
import static sim.portrayal.simple.OrientedPortrayal2D.SHAPE_ARROW;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.field.continuous.Continuous2D;
import sim.portrayal.DrawInfo2D;
import sim.portrayal.Portrayal;
import sim.portrayal.SimplePortrayal2D;
import sim.portrayal.continuous.ContinuousPortrayal2D;
import sim.portrayal.simple.OrientedPortrayal2D;
import sim.portrayal.simple.OvalPortrayal2D;
import sim.util.Bag;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.positions.Positions;

/**
 * A {@link SimulationLevelFactory} that portrays vessels from their
 * {@link Positions}: a moving vessel as an arrow pointing in its direction, and
 * a still vessel as a dot.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public final class VesselsPortrayalFactory
  extends SimulationLevelFactory<ContinuousPortrayal2D>
{

  private static final double SCALE = 0.5;
  private static final Color TRANSPARENT_COLOR = new Color(0, 0, 0, 0);

  private final Factory<
    ? super SimulationScope<Void>,
    ? extends Positions<Vessel>
  > vesselPositions;

  /**
   * @return a continuous-space portrayal that copies vessel positions into its
   *         own {@link Continuous2D} whenever a frame is drawn
   */
  @Override
  protected ContinuousPortrayal2D newInstance(
    final SimulationScope<Void> scope
  ) {
    return new VesselsPortrayal(resolve(vesselPositions, scope).get());
  }

  static final class VesselsPortrayal extends ContinuousPortrayal2D {

    private final Positions<Vessel> vesselPositions;
    private final Continuous2D field;
    private final Map<Object, Double> directionsInRadians = new HashMap<>();
    private final SimplePortrayal2D stillVesselPortrayal = new OvalPortrayal2D(
      LIGHT_GRAY,
      SCALE
    );
    private final OrientedPortrayal2D movingVesselPortrayal =
      new OrientedPortrayal2D(
        new OvalPortrayal2D(TRANSPARENT_COLOR, SCALE),
        0,
        SCALE,
        LIGHT_GRAY,
        SHAPE_ARROW
      ) {
        @Override
        public double getOrientation(
          final Object object,
          final DrawInfo2D info
        ) {
          return checkNotNull(
            directionsInRadians.get(object),
            "Vessel %s has no recorded direction.",
            object
          );
        }
      };

    VesselsPortrayal(final Positions<Vessel> vesselPositions) {
      this.vesselPositions = vesselPositions;
      final ModelGrid modelGrid = vesselPositions.getModelGrid();
      this.field = new Continuous2D(
        1,
        modelGrid.getGridWidth(),
        modelGrid.getGridHeight()
      );
      setField(field);
    }

    @Override
    protected synchronized void hitOrDraw(
      final Graphics2D graphics,
      final DrawInfo2D info,
      final Bag putInHere
    ) {
      // Only refresh from the live positions while drawing a frame, so clicks
      // inspect the drawn snapshot and never race against vessels entering or
      // leaving.
      if (putInHere == null) {
        updateField();
      }
      super.hitOrDraw(graphics, info, putInHere);
    }

    @Override
    public Portrayal getPortrayalForObject(final Object object) {
      return directionsInRadians.containsKey(object)
        ? movingVesselPortrayal
        : stillVesselPortrayal;
    }

    private void updateField() {
      field.clear();
      directionsInRadians.clear();
      vesselPositions.stream().forEach(entry -> {
        final Vessel vessel = entry.getKey();
        field.setObjectLocation(vessel, entry.getValue());
        vesselPositions
          .directionInRadiansOf(vessel)
          .ifPresent(directionInRadians ->
            directionsInRadians.put(vessel, directionInRadians)
          );
      });
    }
  }
}
