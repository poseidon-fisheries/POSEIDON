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

package uk.ac.ox.poseidon.geography.positions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.within;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import sim.util.Double2D;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.routes.Route;
import uk.ac.ox.poseidon.geography.routes.TimedRoute;

final class PositionsTest {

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
  private final Positions<String> positions = new Positions<>(
    now::get,
    MODEL_GRID
  );

  @Test
  void addRecordsPositionAndRefusesDuplicates() {
    final Double2D point = new Double2D(1.5, 2.5);
    positions.add("item-a", point);

    assertThat(positions.positionOf("item-a")).isEqualTo(point);
    assertThat(positions.directionInRadiansOf("item-a")).isEmpty();
    assertThat(positions.getModelGrid()).isSameAs(MODEL_GRID);
    assertThatThrownBy(() -> positions.add("item-a", new Double2D(3, 4)))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("item-a");
  }

  @Test
  void positionAndDirectionFailNamingMissingThing() {
    assertThatThrownBy(() -> positions.positionOf("missing"))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("missing");
    assertThatThrownBy(() -> positions.directionInRadiansOf("missing"))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("missing");
  }

  @Test
  void moveAlongInterpolatesAndReachesEndAtArrivalInstant() {
    final Double2D from = new Double2D(0, 0);
    final Double2D to = new Double2D(10, 0);
    positions.add("mover", from);
    final Route route = new Route(List.of(from, to), List.of(10.0));
    final TimedRoute timedRoute = new TimedRoute(
      route,
      List.of(START, START.plusSeconds(100))
    );

    positions.moveAlong("mover", timedRoute);

    assertThat(positions.positionOf("mover")).isEqualTo(from);
    assertThat(positions.directionInRadiansOf("mover")).contains(0.0);

    now.set(START.plusSeconds(50));
    assertThat(positions.positionOf("mover")).isEqualTo(new Double2D(5, 0));
    assertThat(positions.directionInRadiansOf("mover")).contains(0.0);

    now.set(START.plusSeconds(100));
    assertThat(positions.positionOf("mover")).isEqualTo(to);
    assertThat(positions.directionInRadiansOf("mover")).isEmpty();

    now.set(START.plusSeconds(120));
    assertThat(positions.positionOf("mover")).isEqualTo(to);
    assertThat(positions.directionInRadiansOf("mover")).isEmpty();
  }

  @Test
  void movingThingCanSwitchToNewRouteFromItsCurrentPosition() {
    final Double2D start = new Double2D(0, 0);
    final Double2D firstEnd = new Double2D(10, 0);
    final Double2D secondEnd = new Double2D(5, 10);
    positions.add("mover", start);
    positions.moveAlong(
      "mover",
      new TimedRoute(
        new Route(List.of(start, firstEnd), List.of(10.0)),
        List.of(START, START.plusSeconds(100))
      )
    );

    now.set(START.plusSeconds(50));
    final Double2D midPoint = positions.positionOf("mover");
    positions.moveAlong(
      "mover",
      new TimedRoute(
        new Route(List.of(midPoint, secondEnd), List.of(10.0)),
        List.of(START.plusSeconds(50), START.plusSeconds(150))
      )
    );

    assertThat(positions.positionOf("mover")).isEqualTo(midPoint);
    assertThat(positions.directionInRadiansOf("mover")).hasValueSatisfying(
      angle -> assertThat(angle).isCloseTo(Math.PI / 2, within(1e-9))
    );

    now.set(START.plusSeconds(100));
    assertThat(positions.positionOf("mover")).isEqualTo(new Double2D(5, 5));

    now.set(START.plusSeconds(150));
    assertThat(positions.positionOf("mover")).isEqualTo(secondEnd);
    assertThat(positions.directionInRadiansOf("mover")).isEmpty();
  }

  @Test
  void moveAlongRefusesWrongStartTimeOrPositionOrMissingThing() {
    final Double2D here = new Double2D(1, 2);
    final Double2D elsewhere = new Double2D(3, 4);
    final Double2D dest = new Double2D(5, 6);
    positions.add("thing", here);

    assertThatThrownBy(() ->
      positions.moveAlong(
        "missing",
        new TimedRoute(
          new Route(List.of(here, dest), List.of(1.0)),
          List.of(START, START.plusSeconds(10))
        )
      )
    )
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("missing");
    assertThatThrownBy(() ->
      positions.moveAlong(
        "thing",
        new TimedRoute(
          new Route(List.of(here, dest), List.of(1.0)),
          List.of(START.plusSeconds(1), START.plusSeconds(10))
        )
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("not at the present time");
    assertThatThrownBy(() ->
      positions.moveAlong(
        "thing",
        new TimedRoute(
          new Route(List.of(elsewhere, dest), List.of(1.0)),
          List.of(START, START.plusSeconds(10))
        )
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("not at its current position");
  }

  @Test
  void streamPreservesInsertionOrderAndReflectsRemovals() {
    positions.add("first", new Double2D(1, 1));
    positions.add("second", new Double2D(2, 2));
    positions.add("third", new Double2D(3, 3));
    positions.moveAlong(
      "second",
      new TimedRoute(
        new Route(
          List.of(new Double2D(2, 2), new Double2D(4, 2)),
          List.of(2.0)
        ),
        List.of(START, START.plusSeconds(10))
      )
    );
    now.set(START.plusSeconds(5));

    assertThat(positions.stream()).containsExactly(
      entry("first", new Double2D(1, 1)),
      entry("second", new Double2D(3, 2)),
      entry("third", new Double2D(3, 3))
    );

    positions.remove("second");
    assertThat(positions.stream()).containsExactly(
      entry("first", new Double2D(1, 1)),
      entry("third", new Double2D(3, 3))
    );
  }
}
