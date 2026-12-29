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

package uk.ac.ox.poseidon.fishing.tables;

import com.google.common.collect.Table;
import com.google.common.collect.TreeBasedTable;
import java.util.Map;
import java.util.Optional;
import tech.tablesaw.api.DateTimeColumn;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.StringColumn;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.fishing.catches.disposition.Disposition;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;

/**
 * A {@link ListenerTable} that records one row per species per
 * {@link FishingActionEvent}: the catching vessel, the event's start/end times and
 * end location, and the species' gross catch broken down by {@link Disposition}
 * (retained, discarded alive, discarded dead).
 */
@SuppressWarnings("FieldCanBeLocal")
public class FishingEventListenerTable
  extends ListenerTable<FishingActionEvent>
{

  /** Name of the vessel-ID column. */
  public static final String VESSEL_ID = "vessel_id";
  /** Name of the event start-time column. */
  public static final String START_DATE_TIME = "start_date_time";
  /** Name of the event end-time column. */
  public static final String END_DATE_TIME = "end_date_time";
  /** Name of the event's end-location longitude column. */
  public static final String LONGITUDE = "longitude";
  /** Name of the event's end-location latitude column. */
  public static final String LATITUDE = "latitude";
  /** Name of the species-code column. */
  public static final String SPECIES_CODE = "species_code";
  /** Name of the gross-catch column. */
  public static final String GROSS_CATCH = "gross_catch";
  /** Name of the retained-biomass column. */
  public static final String RETAINED = "retained";
  /** Name of the discarded-alive-biomass column. */
  public static final String DISCARDED_ALIVE = "discarded_alive";
  /** Name of the discarded-dead-biomass column. */
  public static final String DISCARDED_DEAD = "discarded_dead";

  private final StringColumn vesselId = StringColumn.create(VESSEL_ID);
  private final DateTimeColumn startDateTime = DateTimeColumn.create(
    START_DATE_TIME
  );
  private final DateTimeColumn endDateTime = DateTimeColumn.create(
    END_DATE_TIME
  );
  private final DoubleColumn lon = DoubleColumn.create(LONGITUDE);
  private final DoubleColumn lat = DoubleColumn.create(LATITUDE);
  private final StringColumn speciesCode = StringColumn.create(SPECIES_CODE);
  private final DoubleColumn grossCatch = DoubleColumn.create(GROSS_CATCH);
  private final DoubleColumn retained = DoubleColumn.create(RETAINED);
  private final DoubleColumn discardedAlive = DoubleColumn.create(
    DISCARDED_ALIVE
  );
  private final DoubleColumn discardedDead = DoubleColumn.create(
    DISCARDED_DEAD
  );

  /** Creates the table with all ten columns, empty. */
  public FishingEventListenerTable() {
    super(FishingActionEvent.class);
    table.addColumns(
      vesselId,
      startDateTime,
      endDateTime,
      lon,
      lat,
      speciesCode,
      grossCatch,
      retained,
      discardedAlive,
      discardedDead
    );
  }

  /**
   * Appends one row per species involved in {@code event} to {@link #table}.
   */
  @Override
  public void receive(final FishingActionEvent event) {
    final Disposition disposition = event.getOutcome().getDisposition();
    final Map<String, Bucket> buckets = Map.of(
      GROSS_CATCH,
      event.getOutcome().getGrossCatch(),
      RETAINED,
      disposition.getRetained(),
      DISCARDED_ALIVE,
      disposition.getDiscardedAlive(),
      DISCARDED_DEAD,
      disposition.getDiscardedDead()
    );
    // Sorted, so that species rows come out in the same order whatever their
    // hash codes
    final Table<Species, String, Double> table = TreeBasedTable.create();
    buckets.forEach((columnName, bucket) ->
      bucket.forEachBiomassInKg((species, biomassInKg) ->
        table.put(species, columnName, biomassInKg)
      )
    );
    final var endCoordinate = event.getAction().getEndCoordinate();
    table.rowKeySet().forEach(species -> {
      // FIXME: this repeats the event info for each species, which is a
      //  colossal waste of space. We should have some kind of event id (which
      //  needs to be implemented) and store the catch data in a separate table.
      vesselId.append(event.getAction().getAgent().getId());
      startDateTime.append(event.getStartDateTime());
      endDateTime.append(event.getEndDateTime());
      lon.append(endCoordinate.lon);
      lat.append(endCoordinate.lat);
      speciesCode.append(species.getCode());
      buckets.keySet().forEach(columnName ->
        get()
          .doubleColumn(columnName)
          .append(
            Optional.ofNullable(table.get(species, columnName)).orElse(0.0)
          )
      );
    });
  }
}
