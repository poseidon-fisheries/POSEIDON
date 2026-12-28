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
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import sim.field.continuous.Continuous2D;
import sim.portrayal.DrawInfo2D;
import sim.portrayal.LocationWrapper;
import sim.portrayal.simple.OrientedPortrayal2D;
import sim.portrayal.simple.OvalPortrayal2D;
import sim.util.Bag;
import sim.util.Double2D;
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
  void drawsMovingVesselsAsArrowsAndStillVesselsAsDots() {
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
    final VesselsPortrayal portrayal = (VesselsPortrayal) resolve(
      new VesselsPortrayalFactory(globally(vesselPositions)),
      scope
    ).get();

    drawFrame(portrayal);

    final Continuous2D copied = (Continuous2D) portrayal.getField();
    assertThat(copied.getObjectLocation(stillVessel)).isEqualTo(
      new Double2D(1.5, 2.5)
    );
    assertThat(copied.getObjectLocation(movingVessel)).isEqualTo(
      new Double2D(4.0, 3.0)
    );
    assertThat(portrayal.getPortrayalForObject(stillVessel)).isInstanceOf(
      OvalPortrayal2D.class
    );
    assertThat(portrayal.getPortrayalForObject(movingVessel))
      .isInstanceOf(OrientedPortrayal2D.class)
      .satisfies(arrowPortrayal -> {
        final OrientedPortrayal2D arrow = (OrientedPortrayal2D) arrowPortrayal;
        assertThat(arrow.getShape()).isEqualTo(OrientedPortrayal2D.SHAPE_ARROW);
        assertThat(arrow.getOrientation(movingVessel, null)).isCloseTo(
          0.0,
          within(1e-9)
        );
      });

    now.set(START.plusSeconds(100));
    drawFrame(portrayal);

    assertThat(copied.getObjectLocation(movingVessel)).isEqualTo(
      new Double2D(6.0, 3.0)
    );
    assertThat(portrayal.getPortrayalForObject(movingVessel)).isInstanceOf(
      OvalPortrayal2D.class
    );
  }

  @Test
  void clickingUsesTheLastDrawnSnapshotAfterVesselsEnterOrLeave() {
    final Vessel drawnVessel = mock(Vessel.class);
    final Vessel laterVessel = mock(Vessel.class);
    vesselPositions.add(drawnVessel, new Double2D(5.0, 5.0));
    final VesselsPortrayal portrayal = (VesselsPortrayal) resolve(
      new VesselsPortrayalFactory(globally(vesselPositions)),
      scope
    ).get();
    drawFrame(portrayal);

    vesselPositions.remove(drawnVessel);
    vesselPositions.add(laterVessel, new Double2D(5.0, 5.0));

    final Bag hits = new Bag();
    final var bounds = new Rectangle2D.Double(0, 0, 100, 100);
    final var click = new Rectangle2D.Double(49.5, 49.5, 1, 1);
    portrayal.hitObjects(new DrawInfo2D(null, portrayal, bounds, click), hits);

    assertThat(hits.numObjs).isEqualTo(1);
    final LocationWrapper wrapper = (LocationWrapper) hits.get(0);
    assertThat(wrapper.getObject()).isSameAs(drawnVessel);
  }

  private static void drawFrame(final VesselsPortrayal portrayal) {
    final var image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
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
  }
}
