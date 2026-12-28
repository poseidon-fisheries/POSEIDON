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
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.predicates.Factories.condition;
import static uk.ac.ox.poseidon.core.predicates.Factories.equal;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.now;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.regulations.predicates.Factories.fishingAtCellIsPermitted;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.attributes.Factories.stringAttribute;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import sim.field.grid.ObjectGrid2D;
import sim.portrayal.DrawInfo2D;
import uk.ac.ox.poseidon.core.AgentLevelFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.geography.Envelope;
import uk.ac.ox.poseidon.geography.bathymetry.DefaultBathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.regulations.Regulations;

class RegulationGridPortrayalFactoryTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2013, 1, 2, 0, 0);
  private static final Cell CLOSED_TO_FLEET = new Cell(0, 0);
  private static final Cell CLOSED_TO_ONE_VESSEL = new Cell(1, 0);
  private static final Cell OPEN = new Cell(2, 0);

  private final ModelGrid modelGrid = ModelGrid.create(
    3,
    1,
    new Envelope(0, 3, 0, 1)
  );
  private final Simulation simulation = new Scenario(
    NOW,
    Map.of()
  ).startNewSimulation(1);
  private final SimulationScope<Void> scope = SimulationScope.of(simulation);
  private final Positions<Vessel> positions = new Positions<>(
    () -> NOW,
    modelGrid
  );
  private final Fleet fleet = mock(Fleet.class);
  private final Gear oneHourGear = gear(Duration.ofHours(1));
  private final Gear twoHourGear = gear(Duration.ofHours(2));
  private final Vessel firstSeiner = vessel("First seiner", "PS", true);
  private final Vessel secondSeiner = vessel("Second seiner", "PS", true);
  private final AgentLevelFactory<Vessel, Gear> gear =
    new AgentLevelFactory<>() {
      @Override
      protected Gear newInstance(final AgentScope<Vessel> scope) {
        return scope.getAgentLabel().equals(firstSeiner.getLabel())
          ? oneHourGear
          : twoHourGear;
      }
    };

  @Test
  void marksOnlyCellsWhereAllPresentVesselsPassingTheFilterHaveBannedGear() {
    final Vessel trawler = vessel("Trawler", "OTB", true);
    final Vessel absentSeiner = vessel("Absent seiner", "PS", false);
    when(fleet.getVessels()).thenReturn(
      Set.of(firstSeiner, secondSeiner, trawler, absentSeiner)
    );
    resolve(gear, AgentScope.of(scope, firstSeiner)).get();
    resolve(gear, AgentScope.of(scope, secondSeiner)).get();

    final ObjectGrid2D grid = drawGrid(action -> {
      final Cell cell = action.getModelGrid().toCell(action.getStartPoint());
      final Gear ownGear =
        action.getAgent() == firstSeiner ? oneHourGear : twoHourGear;
      // A vessel is allowed the other's gear in the cell closed to both.
      return !(
        (cell.equals(CLOSED_TO_FLEET) && action.getGear() == ownGear) ||
        (cell.equals(CLOSED_TO_ONE_VESSEL) && action.getGear() == oneHourGear)
      );
    });

    assertThat(grid.get(0, 0)).isNotNull();
    assertThat(grid.get(1, 0)).isNull();
    assertThat(grid.get(2, 0)).isNull();
  }

  @Test
  void marksNothingWhenNoVesselOfTheFleetIsActive() {
    final Vessel trawler = vessel("Trawler", "OTB", true);
    when(fleet.getVessels()).thenReturn(Set.of(trawler));

    final ObjectGrid2D grid = drawGrid(_ -> false);

    assertThat(grid.get(0, 0)).isNull();
  }

  @Test
  void marksACellThatClosesDuringTheExpectedFishingAction() {
    when(fleet.getVessels()).thenReturn(Set.of(firstSeiner));
    resolve(gear, AgentScope.of(scope, firstSeiner)).get();
    final LocalDateTime closure = NOW.plusMinutes(30);

    final ObjectGrid2D grid = drawGrid(
      action ->
        !action
          .getModelGrid()
          .toCell(action.getStartPoint())
          .equals(CLOSED_TO_FLEET) || !action.getEndDateTime().isAfter(closure)
    );

    assertThat(grid.get(0, 0)).isNotNull();
    assertThat(grid.get(2, 0)).isNull();
  }

  private ObjectGrid2D drawGrid(
    final Regulations<ExtendedFishingAction> regulations
  ) {
    final var portrayal = resolve(
      RegulationGridPortrayalFactory.builder()
        .legalityCriterion(
          fishingAtCellIsPermitted(gear, globally(regulations), now())
        )
        .fleet(globally(fleet))
        .vesselFilter(
          condition(stringAttribute("main_fishing_gear"), equal("PS"))
        )
        .bathymetric(
          globally(
            new DefaultBathymetricGrid(modelGrid, new double[][] {
              { -1 },
              { -1 },
              { -1 }
            })
          )
        )
        .displayWidth(30)
        .displayHeight(10)
        .build(),
      scope
    ).get();
    final var image = new BufferedImage(30, 10, BufferedImage.TYPE_INT_ARGB);
    final var graphics = image.createGraphics();
    try {
      final var bounds = new Rectangle(0, 0, 30, 10);
      portrayal.draw(
        null,
        graphics,
        new DrawInfo2D(null, portrayal, bounds, bounds)
      );
    } finally {
      graphics.dispose();
    }
    return (ObjectGrid2D) portrayal.getField();
  }

  private Vessel vessel(
    final String label,
    final String gearCode,
    final boolean present
  ) {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getLabel()).thenReturn(label);
    when(vessel.isPresent()).thenReturn(present);
    when(vessel.getAttributes()).thenReturn(
      Map.of("main_fishing_gear", gearCode)
    );
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getHomePort()).thenReturn(Optional.of(mock(Port.class)));
    when(vessel.getVesselPositions()).thenReturn(positions);
    return vessel;
  }

  private static Gear gear(final Duration expectedDuration) {
    final Gear gear = mock(Gear.class);
    when(gear.getExpectedFishingEventDuration()).thenReturn(expectedDuration);
    return gear;
  }
}
