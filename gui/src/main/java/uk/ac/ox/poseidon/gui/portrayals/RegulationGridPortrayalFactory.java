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

package uk.ac.ox.poseidon.gui.portrayals;

import static java.time.temporal.ChronoField.*;
import static uk.ac.ox.poseidon.core.MasonUtils.bagToStream;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.temporal.Factories.clock;
import static uk.ac.ox.poseidon.gui.portrayals.RegulationGridPortrayalFactory.UpdateFrequency.EVERY_DAY;

import java.awt.*;
import java.io.IOException;
import java.time.temporal.TemporalField;
import java.util.Objects;
import javax.imageio.ImageIO;
import lombok.*;
import lombok.experimental.SuperBuilder;
import sim.field.grid.ObjectGrid2D;
import sim.portrayal.DrawInfo2D;
import sim.portrayal.grid.ObjectGridPortrayal2D;
import sim.portrayal.simple.ImagePortrayal2D;
import uk.ac.ox.poseidon.core.Clock;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationLevelFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.bathymetry.BathymetricGrid;
import uk.ac.ox.poseidon.geography.grids.Cell;

/**
 * A {@link SimulationLevelFactory} that overlays a checkered texture on cells
 * where fishing is currently forbidden for every present vessel passing the
 * vessel filter, i.e. cells closed to all those vessels, recomputed once per
 * {@link UpdateFrequency#EVERY_DAY day} rather than on every draw. Cells closed
 * to only some of them, e.g. to the vessels of a port under a temporary
 * closure, are not marked. If no vessel passing the filter is present, no cell
 * is marked.
 * <p>
 * The legality criterion decides what counts as forbidden. One that judges a
 * whole expected fishing action starting now also forbids a cell that closes
 * before the action would end.
 */
@Getter
@ToString
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
public class RegulationGridPortrayalFactory
  extends SimulationLevelFactory<ObjectGridPortrayal2D>
{

  /** Reports whether the given vessel may fish at the given cell. */
  private final ReporterFactory<
    ? super SimulationScope<Void>,
    ? super Vessel,
    ? super Cell,
    Boolean
  > legalityCriterion;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends VesselField
  > vesselField;
  private final ReporterFactory<
    ? super SimulationScope<Void>,
    ? super Vessel,
    ? super Void,
    Boolean
  > vesselFilter;
  private final Factory<
    ? super SimulationScope<Void>,
    ? extends BathymetricGrid
  > bathymetric;
  private final int displayWidth;
  private final int displayHeight;

  /**
   * @return a portrayal overlaying a checkered texture on cells currently
   *         forbidden to fish
   */
  @Override
  protected ObjectGridPortrayal2D newInstance(
    final SimulationScope<Void> scope
  ) {
    return new Portrayal(
      resolve(legalityCriterion, scope).get(),
      resolve(clock(), scope).get(),
      resolve(vesselField, scope).get(),
      resolve(vesselFilter, scope).get(),
      resolve(bathymetric, scope).get(),
      EVERY_DAY,
      displayWidth,
      displayHeight
    );
  }

  @RequiredArgsConstructor
  enum UpdateFrequency {
    EVERY_DAY(EPOCH_DAY),
    EVERY_MONTH(PROLEPTIC_MONTH),
    EVERY_YEAR(YEAR);

    private final TemporalField field;
  }

  static class Portrayal extends ObjectGridPortrayal2D {

    private static final Image texture;

    static {
      try {
        texture = ImageIO.read(
          Objects.requireNonNull(
            RegulationGridPortrayalFactory.class.getResource(
              "/images/checkered.png"
            )
          )
        );
      } catch (final IOException e) {
        throw new RuntimeException(e);
      }
    }

    private final Reporter<
      ? super Vessel,
      ? super Cell,
      Boolean
    > legalityCriterion;
    private final Clock clock;
    private final VesselField vesselField;
    private final Reporter<? super Vessel, ? super Void, Boolean> vesselFilter;
    private final BathymetricGrid bathymetricGrid;
    private final ObjectGrid2D grid;
    private final UpdateFrequency updateFrequency;
    private long lastUpdated;

    Portrayal(
      final Reporter<? super Vessel, ? super Cell, Boolean> legalityCriterion,
      final Clock clock,
      final VesselField vesselField,
      final Reporter<? super Vessel, ? super Void, Boolean> vesselFilter,
      final BathymetricGrid bathymetricGrid,
      final UpdateFrequency updateFrequency,
      final int displayWidth,
      final int displayHeight
    ) {
      super();
      this.legalityCriterion = legalityCriterion;
      this.vesselField = vesselField;
      this.vesselFilter = vesselFilter;
      this.bathymetricGrid = bathymetricGrid;
      final int gridWidth = bathymetricGrid.getModelGrid().getGridWidth();
      final int gridHeight = bathymetricGrid.getModelGrid().getGridHeight();
      this.grid = new ObjectGrid2D(gridWidth, gridHeight);
      this.clock = clock;
      this.updateFrequency = updateFrequency;
      setField(grid);

      final Image scaledImage = texture.getScaledInstance(
        displayWidth / gridWidth,
        displayHeight / gridHeight,
        Image.SCALE_DEFAULT
      );

      setPortrayalForNonNull(new ImagePortrayal2D(scaledImage));
    }

    @Override
    public void draw(
      final Object object,
      final Graphics2D graphics,
      final DrawInfo2D info
    ) {
      final long currentFieldValue = clock
        .now()
        .toLocalDate()
        .getLong(updateFrequency.field);
      if (currentFieldValue != lastUpdated) {
        updateGrid();
        lastUpdated = currentFieldValue;
      }
      super.draw(object, graphics, info);
    }

    private void updateGrid() {
      final var filteredVessels = bagToStream(
        vesselField.getField().allObjects,
        Vessel.class
      )
        .filter(Vessel::isPresent)
        .filter(vessel -> vesselFilter.apply(vessel, null))
        .toList();
      bathymetricGrid.getActiveWaterCells().forEach(cell -> {
        final boolean forbidden =
          !filteredVessels.isEmpty() &&
          filteredVessels
            .stream()
            .noneMatch(vessel -> legalityCriterion.apply(vessel, cell));
        grid.field[cell.getX()][cell.getY()] = forbidden ? "FORBIDDEN" : null;
      });
    }
  }
}
