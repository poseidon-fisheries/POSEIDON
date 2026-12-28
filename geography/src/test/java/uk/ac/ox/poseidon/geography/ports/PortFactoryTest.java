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

package uk.ac.ox.poseidon.geography.ports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.geography.ports.Factories.port;

import java.util.List;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;

final class PortFactoryTest {

  @Test
  void findsTheClosestPointOnANeighbouringLandCellsCoast() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { -1, 0, 0 },
      { 0, 0, 0 },
      { 0, 0, 0 },
      { 0, -1, 0 }
    });

    final Port port = createPort(bathymetricGrid, new Coordinate(1.95, 1.05));

    assertThat(port.getPoint().x).isEqualTo(3);
    assertThat(port.getPoint().y).isBetween(1.9, 2.0);
    assertThat(port.getCell()).isEqualTo(new Cell(1, 1));
  }

  @Test
  void findsTheNearestPointOnAMeridianOverTheRoundEarth() {
    final var modelGrid = ModelGrid.create(2, 1, new Envelope(-60, 60, 0, 60));
    final var bathymetricGrid = new DefaultBathymetricGrid(
      modelGrid,
      new double[][] { { 0 }, { -1 } }
    );

    final Port port = createPort(bathymetricGrid, new Coordinate(-30, 30));
    final Coordinate coordinate = modelGrid.toCoordinate(port.getPoint());

    assertThat(coordinate.lon).isZero();
    assertThat(coordinate.lat).isCloseTo(33.69006752598, within(1e-10));
  }

  @Test
  void acceptsACornerWhereLandTouchesWater() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { -1, 0 },
      { 0, 0 }
    });

    final Port port = createPort(bathymetricGrid, new Coordinate(1.5, 0.5));

    assertThat(port.getPoint()).isEqualTo(new Double2D(1, 1));
    assertThat(port.getCell()).isEqualTo(new Cell(1, 1));
  }

  @Test
  void aHarbourMidwayBetweenTwoCoastsGetsTheWesternOne() {
    final var modelGrid = ModelGrid.create(
      3,
      1,
      new Envelope(-1.5, 1.5, -0.5, 0.5)
    );
    final var bathymetricGrid = new DefaultBathymetricGrid(
      modelGrid,
      new double[][] { { -1 }, { 0 }, { -1 } }
    );

    final Port port = createPort(bathymetricGrid, new Coordinate(0, 0));

    assertThat(port.getPoint()).isEqualTo(new Double2D(1, 0.5));
  }

  @Test
  void refusesAHarbourWithNoCoastNearbyNamingThePort() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { -1 },
      { 0 },
      { 0 },
      { 0 },
      { 0 },
      { 0 },
      { -1 }
    });

    assertThatIllegalArgumentException()
      .isThrownBy(() -> createPort(bathymetricGrid, new Coordinate(3.5, 0.5)))
      .withMessageContaining("Port P");
  }

  @Test
  void waterExcludedFromTheBiologyStillFormsACoast() {
    final var modelGrid = ModelGrid.create(
      2,
      1,
      new Envelope(0, 2, 0, 1)
    ).withActiveCells(List.of(new Cell(0, 0)));
    final var bathymetricGrid = new DefaultBathymetricGrid(
      modelGrid,
      new double[][] { { 0 }, { -1 } }
    );

    final Port port = createPort(bathymetricGrid, new Coordinate(0.75, 0.5));

    assertThat(port.getPoint().x).isEqualTo(1);
    assertThat(port.getCell()).isEqualTo(new Cell(0, 0));
  }

  @Test
  void aHarbourJustOutsideTheMapCanFindACoast() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { 0 },
      { -1 }
    });

    final Port port = createPort(bathymetricGrid, new Coordinate(-0.1, 0.5));

    assertThat(port.getPoint().x).isEqualTo(1);
    assertThat(port.getCell()).isEqualTo(new Cell(0, 0));
  }

  @Test
  void refusesAHarbourWithAMissingLongitude() {
    final var bathymetricGrid = new DefaultBathymetricGrid(new double[][] {
      { 0 },
      { -1 }
    });

    assertThatIllegalArgumentException()
      .isThrownBy(() ->
        createPort(bathymetricGrid, new Coordinate(Double.NaN, 0.5))
      )
      .withMessageContaining("Port P")
      .withMessageContaining("NaN");
  }

  private static Port createPort(
    final BathymetricGrid bathymetricGrid,
    final Coordinate coordinate
  ) {
    return resolve(
      port("P", "Port P", globally(coordinate), globally(bathymetricGrid)),
      GLOBAL_SCOPE
    ).get();
  }
}
