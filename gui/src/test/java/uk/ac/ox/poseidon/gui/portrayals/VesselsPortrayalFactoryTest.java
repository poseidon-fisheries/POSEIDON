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

package uk.ac.ox.poseidon.gui.portrayals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sim.field.continuous.Continuous2D;
import sim.portrayal.DrawInfo2D;
import sim.portrayal.LocationWrapper;
import sim.util.Bag;
import sim.util.Double2D;
import sim.util.Int2D;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;
import uk.ac.ox.poseidon.gui.portrayals.VesselsPortrayalFactory.VesselsPortrayal;

final class VesselsPortrayalFactoryTest {

  private static final LocalDateTime START = LocalDateTime.of(
    2026,
    1,
    1,
    12,
    0,
    0
  );
  private static final ModelGrid MODEL_GRID = ModelGrid.create(
    10,
    10,
    new Envelope(0, 10, 0, 10)
  );

  private static final Double2D CENTRE = new Double2D(5.0, 5.0);

  private final AtomicReference<LocalDateTime> now = new AtomicReference<>(
    START
  );
  private final Positions<Vessel> vesselPositions = new Positions<>(
    now::get,
    MODEL_GRID
  );
  private final Simulation simulation = new Scenario(
    START,
    Map.of()
  ).startNewSimulation(1);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);

  @Test
  void drawsVesselsWhereTheyAreNow() {
    final Vessel stillVessel = mock(Vessel.class);
    final Vessel movingVessel = mock(Vessel.class);
    vesselPositions.add(stillVessel, new Double2D(1.5, 2.5));
    vesselPositions.add(movingVessel, new Double2D(2.0, 3.0));
    vesselPositions.moveAlong(
      movingVessel,
      new TimedRoute(
        new Route(
          List.of(new Double2D(2.0, 3.0), new Double2D(6.0, 3.0)),
          List.of(4.0)
        ),
        List.of(START, START.plusSeconds(100))
      )
    );
    now.set(START.plusSeconds(50));
    final VesselsPortrayal portrayal = newPortrayal();

    drawFrame(portrayal);

    final Continuous2D copiedField = (Continuous2D) portrayal.getField();
    assertThat(copiedField.getObjectLocation(stillVessel)).isEqualTo(
      new Double2D(1.5, 2.5)
    );
    assertThat(copiedField.getObjectLocation(movingVessel)).isEqualTo(
      new Double2D(4.0, 3.0)
    );

    now.set(START.plusSeconds(100));
    drawFrame(portrayal);

    assertThat(copiedField.getObjectLocation(movingVessel)).isEqualTo(
      new Double2D(6.0, 3.0)
    );
  }

  @ParameterizedTest
  @ValueSource(ints = { 0, 45, 90, 135, 180, 225, 270, 315 })
  void drawsMovingVesselsAsTrianglesPointingInTheirDirection(
    final int directionInDegrees
  ) {
    final double directionInRadians = Math.toRadians(directionInDegrees);
    replaceVesselsWithOneMovingThroughCentre(directionInRadians);

    final BufferedImage image = drawFrame(newPortrayal());

    final List<Double2D> offsets = pixelOffsetsAlongAndAcross(
      image,
      directionInRadians
    );
    final double length = extent(offsets, Double2D::getX);
    final double width = extent(offsets, Double2D::getY);
    final double frontWidth = extent(
      offsets
        .stream()
        .filter(offset -> offset.x > 1.5)
        .toList(),
      Double2D::getY
    );
    final double rearWidth = extent(
      offsets
        .stream()
        .filter(offset -> offset.x < -1.5)
        .toList(),
      Double2D::getY
    );
    assertThat(length).isGreaterThan(1.4 * width);
    assertThat(frontWidth).isLessThan(0.75 * rearWidth);
    assertIsWhiteWithBlackOutline(image);
  }

  @Test
  void drawsVesselsThatHaveArrivedAsDotsShorterThanTheTriangles() {
    replaceVesselsWithOneMovingThroughCentre(0);
    final VesselsPortrayal portrayal = newPortrayal();
    final BufferedImage movingVesselImage = drawFrame(portrayal);

    now.set(START.plusSeconds(100));
    final BufferedImage arrivedVesselImage = drawFrame(portrayal);

    final List<Double2D> triangleOffsets = pixelOffsetsAlongAndAcross(
      movingVesselImage,
      0
    );
    final List<Double2D> dotOffsets = pixelOffsetsAlongAndAcross(
      arrivedVesselImage,
      0
    );
    final double dotDiameter = extent(dotOffsets, Double2D::getX);
    assertThat(extent(dotOffsets, Double2D::getY)).isEqualTo(dotDiameter);
    assertThat(extent(triangleOffsets, Double2D::getX)).isGreaterThan(
      1.2 * dotDiameter
    );
    assertIsWhiteWithBlackOutline(arrivedVesselImage);
  }

  @Test
  void clickingUsesTheLastDrawnSnapshotAfterVesselsEnterOrLeave() {
    final Vessel drawnVessel = mock(Vessel.class);
    final Vessel laterVessel = mock(Vessel.class);
    vesselPositions.add(drawnVessel, new Double2D(5.0, 5.0));
    final VesselsPortrayal portrayal = newPortrayal();
    drawFrame(portrayal);

    vesselPositions.remove(drawnVessel);
    vesselPositions.add(laterVessel, new Double2D(5.0, 5.0));

    assertThat(vesselsClickedAt(portrayal, 50, 50)).containsExactly(
      drawnVessel
    );
  }

  @Test
  void clickingAnywhereOnATriangleSelectsItsVessel() {
    final Vessel vessel = replaceVesselsWithOneMovingThroughCentre(0);
    final VesselsPortrayal portrayal = newPortrayal();
    drawFrame(portrayal);

    assertThat(vesselsClickedAt(portrayal, 55, 50)).containsExactly(vessel);
    assertThat(vesselsClickedAt(portrayal, 45, 50)).containsExactly(vessel);
    assertThat(vesselsClickedAt(portrayal, 53, 54)).isEmpty();
  }

  private static List<Object> vesselsClickedAt(
    final VesselsPortrayal portrayal,
    final double x,
    final double y
  ) {
    final Bag hits = new Bag();
    final var bounds = new Rectangle2D.Double(0, 0, 100, 100);
    final var click = new Rectangle2D.Double(x - 0.5, y - 0.5, 1, 1);
    portrayal.hitObjects(new DrawInfo2D(null, portrayal, bounds, click), hits);
    return Stream.of(hits.toArray())
      .map(hit -> ((LocationWrapper) hit).getObject())
      .toList();
  }

  private VesselsPortrayal newPortrayal() {
    return (VesselsPortrayal) resolve(
      new VesselsPortrayalFactory(globally(vesselPositions)),
      scope
    ).get();
  }

  /**
   * Leaves one vessel in {@link #vesselPositions}, at {@link #CENTRE} and under
   * way in the given direction.
   */
  private Vessel replaceVesselsWithOneMovingThroughCentre(
    final double directionInRadians
  ) {
    vesselPositions
      .stream()
      .forEach(entry -> vesselPositions.remove(entry.getKey()));
    final Vessel vessel = mock(Vessel.class);
    final Double2D halfRouteOffset = new Double2D(2, 0).rotate(
      directionInRadians
    );
    final Double2D departurePoint = CENTRE.subtract(halfRouteOffset);
    vesselPositions.add(vessel, departurePoint);
    vesselPositions.moveAlong(
      vessel,
      new TimedRoute(
        new Route(
          List.of(departurePoint, CENTRE.add(halfRouteOffset)),
          List.of(4.0)
        ),
        List.of(START, START.plusSeconds(100))
      )
    );
    now.set(START.plusSeconds(50));
    return vessel;
  }

  /**
   * @return the drawn pixels, as offsets from the image's centre along (x) and
   *         across (y) the given direction
   */
  private static List<Double2D> pixelOffsetsAlongAndAcross(
    final BufferedImage image,
    final double directionInRadians
  ) {
    return drawnPixels(image)
      .stream()
      .map(pixel ->
        new Double2D(pixel.x + 0.5 - 50, pixel.y + 0.5 - 50).rotate(
          -directionInRadians
        )
      )
      .toList();
  }

  private static double extent(
    final List<Double2D> pixels,
    final ToDoubleFunction<Double2D> coordinate
  ) {
    final DoubleSummaryStatistics statistics = pixels
      .stream()
      .mapToDouble(coordinate)
      .summaryStatistics();
    return statistics.getMax() - statistics.getMin() + 1;
  }

  private static void assertIsWhiteWithBlackOutline(final BufferedImage image) {
    assertThat(drawnPixels(image))
      .extracting(pixel -> new Color(image.getRGB(pixel.x, pixel.y)))
      .allSatisfy(colour ->
        assertThat(List.of(colour.getRed(), colour.getGreen())).containsOnly(
          colour.getBlue()
        )
      )
      .anyMatch(colour -> colour.getRed() > 240)
      .anyMatch(colour -> colour.getRed() < 80);
  }

  private static List<Int2D> drawnPixels(final BufferedImage image) {
    final List<Int2D> pixels = new ArrayList<>();
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        final int alpha = image.getRGB(x, y) >>> 24;
        if (alpha > 127) {
          pixels.add(new Int2D(x, y));
        }
      }
    }
    return pixels;
  }

  private static BufferedImage drawFrame(final VesselsPortrayal portrayal) {
    final BufferedImage image = new BufferedImage(
      100,
      100,
      BufferedImage.TYPE_INT_ARGB
    );
    final var graphics = image.createGraphics();
    try {
      final var bounds = new Rectangle2D.Double(0, 0, 100, 100);
      portrayal.draw(
        null,
        graphics,
        new DrawInfo2D(null, portrayal, bounds, bounds)
      );
    } finally {
      graphics.dispose();
    }
    return image;
  }
}
