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

import static java.awt.Color.BLACK;
import static java.awt.Color.WHITE;
import static java.awt.RenderingHints.KEY_ANTIALIASING;
import static java.awt.RenderingHints.KEY_STROKE_CONTROL;
import static java.awt.RenderingHints.VALUE_ANTIALIAS_ON;
import static java.awt.RenderingHints.VALUE_STROKE_PURE;
import static java.awt.geom.AffineTransform.getTranslateInstance;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import sim.field.continuous.Continuous2D;
import sim.portrayal.DrawInfo2D;
import sim.portrayal.SimplePortrayal2D;
import sim.portrayal.continuous.ContinuousPortrayal2D;
import sim.util.Bag;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.positions.Positions;

/**
 * A {@link SimulationLevelFactory} that portrays vessels from their
 * {@link Positions}: a moving vessel as a triangle pointing in its direction,
 * and a still vessel as a dot. Both are white with a black outline, so that
 * they stand out on light and dark maps alike.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public final class VesselsPortrayalFactory
  extends SimulationLevelFactory<ContinuousPortrayal2D>
{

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

    VesselsPortrayal(final Positions<Vessel> vesselPositions) {
      this.vesselPositions = vesselPositions;
      final ModelGrid modelGrid = vesselPositions.getModelGrid();
      this.field = new Continuous2D(
        1,
        modelGrid.getGridWidth(),
        modelGrid.getGridHeight()
      );
      setField(field);
      setPortrayalForAll(new SingleVesselPortrayal());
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

    /** Draws one vessel at a time, at a size that grows with zoom. */
    private final class SingleVesselPortrayal extends SimplePortrayal2D {

      private static final double TRIANGLE_LENGTH_IN_CELLS = 1.0;
      private static final double TRIANGLE_WIDTH_IN_CELLS =
        TRIANGLE_LENGTH_IN_CELLS / 2;
      // Gives the dot the area of the triangle, so that neither looks bigger.
      private static final double DOT_DIAMETER_IN_CELLS = Math.sqrt(
        (2 * TRIANGLE_LENGTH_IN_CELLS * TRIANGLE_WIDTH_IN_CELLS) / Math.PI
      );
      private static final double CLICK_MARGIN_IN_PIXELS = 1;
      private static final Stroke OUTLINE_STROKE = new BasicStroke(
        1,
        BasicStroke.CAP_ROUND,
        BasicStroke.JOIN_ROUND
      );

      @Override
      public void draw(
        final Object object,
        final Graphics2D graphics,
        final DrawInfo2D info
      ) {
        final Shape vesselShape = vesselShape(object, info);
        final Graphics2D smoothGraphics = (Graphics2D) graphics.create();
        // At this size, a dot drawn without smoothing comes out square.
        smoothGraphics.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);
        smoothGraphics.setRenderingHint(KEY_STROKE_CONTROL, VALUE_STROKE_PURE);
        smoothGraphics.setPaint(WHITE);
        smoothGraphics.fill(vesselShape);
        smoothGraphics.setPaint(BLACK);
        smoothGraphics.setStroke(OUTLINE_STROKE);
        smoothGraphics.draw(vesselShape);
        smoothGraphics.dispose();
      }

      /**
       * @return whether the vessel is drawn within a pixel of the clicked area,
       *         as so small a mark is hard to click exactly
       */
      @Override
      public boolean hitObject(final Object object, final DrawInfo2D range) {
        return vesselShape(object, range).intersects(
          range.clip.x - CLICK_MARGIN_IN_PIXELS,
          range.clip.y - CLICK_MARGIN_IN_PIXELS,
          range.clip.width + 2 * CLICK_MARGIN_IN_PIXELS,
          range.clip.height + 2 * CLICK_MARGIN_IN_PIXELS
        );
      }

      private Shape vesselShape(final Object vessel, final DrawInfo2D info) {
        final double cellSizeInPixels = Math.min(
          info.draw.width,
          info.draw.height
        );
        final AffineTransform transform = getTranslateInstance(
          info.draw.x,
          info.draw.y
        );
        transform.scale(cellSizeInPixels, cellSizeInPixels);
        final Double directionInRadians = directionsInRadians.get(vessel);
        final Shape shapeInCells;
        if (directionInRadians == null) {
          shapeInCells = new Ellipse2D.Double(
            -DOT_DIAMETER_IN_CELLS / 2,
            -DOT_DIAMETER_IN_CELLS / 2,
            DOT_DIAMETER_IN_CELLS,
            DOT_DIAMETER_IN_CELLS
          );
        } else {
          transform.rotate(directionInRadians);
          shapeInCells = triangle();
        }
        return transform.createTransformedShape(shapeInCells);
      }

      private static Shape triangle() {
        final Path2D triangle = new Path2D.Double();
        triangle.moveTo(TRIANGLE_LENGTH_IN_CELLS / 2, 0);
        triangle.lineTo(
          -TRIANGLE_LENGTH_IN_CELLS / 2,
          TRIANGLE_WIDTH_IN_CELLS / 2
        );
        triangle.lineTo(
          -TRIANGLE_LENGTH_IN_CELLS / 2,
          -TRIANGLE_WIDTH_IN_CELLS / 2
        );
        triangle.closePath();
        return triangle;
      }
    }
  }
}
