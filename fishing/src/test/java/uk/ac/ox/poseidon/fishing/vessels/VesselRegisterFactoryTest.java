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

package uk.ac.ox.poseidon.fishing.vessels;

import static java.time.Duration.ofDays;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.schedule.Factories.scheduledByDateTime;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.fleet;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselRegister;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tech.tablesaw.api.Table;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.tasks.VesselTask;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.AttributeUpdate;
import uk.ac.ox.poseidon.fishing.vessels.VesselStatement.HomePortUpdate;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Absent;
import uk.ac.ox.poseidon.fishing.vessels.Whereabouts.Docked;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.Ports;
import uk.ac.ox.poseidon.geography.positions.Positions;
import uk.ac.ox.poseidon.io.ScenarioLoader;
import uk.ac.ox.poseidon.io.ScenarioWriter;

class VesselRegisterFactoryTest {

  private static final LocalDateTime START = LocalDateTime.of(2001, 1, 1, 0, 0);
  private static final String COLUMNS = """
  cfr,name_of_vessel,place_of_registration,event,event_start_date,event_end_date,t1,t2
  """;
  private static final Cell P1_CELL = new Cell(1, 1);

  @SuppressWarnings("unchecked")
  private final Positions<Vessel> positions = mock(
    Positions.class,
    org.mockito.Mockito.RETURNS_DEEP_STUBS
  );

  private final Ports ports = mock(Ports.class);
  private final Port p1 = mock(Port.class);
  private final Port p2 = mock(Port.class);
  /** The attributes each vessel had at each start of its behaviour. */
  private final Map<String, List<Map<String, Object>>> attributesSeen =
    new LinkedHashMap<>();
  private Simulation simulation;
  private Fleet fleet;

  /**
   * A behaviour that records its vessel's attributes as it starts, then runs
   * for a day.
   */
  private final class RecordingTask extends VesselTask {

    @Override
    public Status execute() {
      return getStatus() == Status.RUNNING ? Status.SUCCEEDED : recordStart();
    }

    private Status recordStart() {
      attributesSeen
        .computeIfAbsent(getVessel().getId(), _ -> new ArrayList<>())
        .add(getVessel().getAttributes());
      return runFor(ofDays(1));
    }
  }

  @BeforeEach
  void stubPorts() {
    when(ports.portWithCode("P1")).thenReturn(Optional.of(p1));
    when(ports.portWithCode("P2")).thenReturn(Optional.of(p2));
    when(ports.portWithCode("P3")).thenReturn(Optional.empty());
    when(p1.getPoint()).thenReturn(P1_CELL.getPoint());
    when(p2.getPoint()).thenReturn(new Cell(2, 2).getPoint());
  }

  private static VesselRegisterFactory register(
    final Factory<? super SimulationScope<?>, ? extends Table> table,
    final Factory<
      ? super SimulationScope<?>,
      ? extends VesselSpecification
    > vesselSpecification,
    final String eventDateColumn,
    final List<String> attributeColumns,
    final List<String> creationCodes,
    final List<String> changeCodes,
    final List<String> exitCodes
  ) {
    return vesselRegister(
      table,
      vesselSpecification,
      "cfr",
      "event",
      eventDateColumn,
      "place_of_registration",
      attributeColumns,
      creationCodes,
      changeCodes,
      exitCodes
    );
  }

  private static VesselRegisterFactory register(
    final Factory<? super SimulationScope<?>, ? extends Table> table,
    final Factory<
      ? super SimulationScope<?>,
      ? extends VesselSpecification
    > vesselSpecification,
    final List<String> attributeColumns
  ) {
    return register(
      table,
      vesselSpecification,
      "event_start_date",
      attributeColumns,
      List.of("CEN", "CST", "IMP", "CHA"),
      List.of("MOD"),
      List.of("DES", "EXP", "RET")
    );
  }

  private void startSimulation(final String rows) {
    startSimulation(
      List.of("name_of_vessel", "place_of_registration", "t1", "t2"),
      rows
    );
  }

  private void startSimulation(
    final List<String> attributeColumns,
    final String rows
  ) {
    startSimulation("event_start_date", attributeColumns, rows);
  }

  private void startSimulation(
    final String eventDateColumn,
    final List<String> attributeColumns,
    final String rows
  ) {
    final var fleet = fleet(globally(positions), globally(ports));
    final var vesselSpecification = vesselSpecification(
      fleet,
      vesselComponentFactory(scope -> new RecordingTask())
    );
    simulation = Scenario.builder()
      .startingDateTime(dateTime(START))
      .component("fleet", fleet)
      .component("vesselSpecification", vesselSpecification)
      .component(
        "vesselRegister",
        scheduledByDateTime(
          register(
            tableFromCsvString(COLUMNS + rows),
            vesselSpecification,
            eventDateColumn,
            attributeColumns,
            List.of("CEN", "CST", "IMP", "CHA"),
            List.of("MOD"),
            List.of("DES", "EXP", "RET")
          )
        )
      )
      .build()
      .startNewSimulation();
    this.fleet = simulation.getComponent(Fleet.class);
  }

  private Vessel vessel(final String id) {
    return fleet.getVessel(id).orElseThrow();
  }

  /** Steps until {@code dateTime}, excluded. */
  private void stepUntil(final LocalDateTime dateTime) {
    simulation.getTemporalSchedule().stepUntil(simulation, dateTime);
  }

  @Test
  void rowsAtOrBeforeTheStartFoldInDateOrderIntoOneCreationAtTheStart() {
    startSimulation(
      """
      V1,Vee Uno,P2,MOD,2000-06-01,,2,NA
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee Uno,P2,MOD,2001-01-01,,3,NA
      """
    );
    assertThat(fleet.getVessels()).isEmpty();
    stepUntil(START.plusSeconds(1));

    assertThat(vessel("V1").getAttributes()).containsExactly(
      entry("name_of_vessel", "Vee Uno"),
      entry("place_of_registration", "P2"),
      entry("t1", 3)
    );
    assertThat(vessel("V1").getHomePort()).containsSame(p2);
    assertThat(attributesSeen.get("V1")).hasSize(1);
  }

  @Test
  void aVesselThatExitedByTheStartIsNeverCreatedAndItsExitIsRecorded() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,DES,2000-06-01,,1,a
      V1,Vee One,P1,MOD,2001-01-02,,2,a
      """
    );
    stepUntil(START.plusSeconds(1));
    assertThat(fleet.getVessels()).isEmpty();

    assertThatThrownBy(() -> stepUntil(START.plusDays(2)))
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("2000-06-01");
  }

  @Test
  void aLaterCreationCreatesTheVesselOnItsDate() {
    startSimulation(
      """
      V2,Vee Two,P1,CST,2001-01-05,,1,a
      """
    );
    stepUntil(START.plusDays(4));
    assertThat(fleet.getVessel("V2")).isEmpty();

    stepUntil(START.plusDays(4).plusSeconds(1));
    assertThat(vessel("V2").getAttributes()).containsEntry("t1", 1);
  }

  @Test
  void aLaterChangeTakesEffectAtTheVesselsStepBoundaryAndAMissingValueIsAbsent() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,MOD,2001-01-01,,1,a
      V1,Vee Uno,P1,MOD,2001-01-02,,9,NA
      """
    );
    stepUntil(START.plusDays(2));

    // The change due on the day the first behaviour cycle ends takes effect
    // in the same step, before the next behaviour cycle starts.
    assertThat(attributesSeen.get("V1")).containsExactly(
      Map.of(
        "name_of_vessel",
        "Vee One",
        "place_of_registration",
        "P1",
        "t1",
        1,
        "t2",
        "a"
      ),
      Map.of(
        "name_of_vessel",
        "Vee Uno",
        "place_of_registration",
        "P1",
        "t1",
        9
      )
    );
  }

  @Test
  void aChangeDueAtTheInstantOfACreationIsInTheVesselsFirstStep() {
    startSimulation(
      """
      V2,Vee Two,P1,CST,2001-01-05,,1,a
      V2,Vee Two,P1,MOD,2001-01-05,,7,a
      """
    );
    stepUntil(START.plusDays(5));

    assertThat(attributesSeen.get("V2")).hasSize(1);
    assertThat(attributesSeen.get("V2").getFirst()).containsEntry("t1", 7);
  }

  @Test
  void aHomePortCodeNamingNoPortLeavesTheVesselAbsentUntilAChangeNamesOne() {
    startSimulation(
      """
      V1,Vee One,P3,CEN,2000-01-01,,1,a
      V1,Vee One,P1,MOD,2001-01-03,,1,a
      """
    );
    stepUntil(START.plusDays(2));
    final Vessel vessel = vessel("V1");
    assertThat(vessel.getHomePort()).isEmpty();
    assertThat(vessel.isPresent()).isFalse();
    assertThat(attributesSeen).isEmpty();
    verify(positions, never()).add(eq(vessel), any());

    stepUntil(START.plusDays(2).plusSeconds(1));
    assertThat(vessel.isPresent()).isTrue();
    verify(positions).add(eq(vessel), any());
    assertThat(attributesSeen.get("V1")).hasSize(1);
  }

  @Test
  void aRowChangingOnlyAnAttributeLeavesAHomePortMovedByAnotherSourceAlone() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,MOD,2001-01-03,,5,a
      """
    );
    stepUntil(START.plusDays(1));
    fleet.queue("V1", new HomePortUpdate(Optional.of("P2")));
    stepUntil(START.plusDays(4));

    assertThat(vessel("V1").getHomePort()).containsSame(p2);
    assertThat(vessel("V1").getAttributes()).containsEntry("t1", 5);
  }

  @Test
  void aRowLeavingAnAttributeUnchangedLeavesAnotherSourcesValueAlone() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,MOD,2001-01-03,,5,a
      """
    );
    stepUntil(START.plusDays(1));
    fleet.queue(
      "V1",
      new AttributeUpdate(
        ImmutableMap.of("name_of_vessel", "Other"),
        ImmutableSet.of()
      )
    );
    stepUntil(START.plusDays(4));

    assertThat(vessel("V1").getAttributes())
      .containsEntry("name_of_vessel", "Other")
      .containsEntry("t1", 5);
  }

  @Test
  void aVesselMovedOutOfTheModelAndBackIsAbsentThenPresentAtItsNewHomePort() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P3,MOD,2001-01-03,,1,a
      V1,Vee One,P2,MOD,2001-01-06,,1,a
      """
    );
    stepUntil(START.plusDays(4));
    assertThat(vessel("V1").getWhereabouts()).isEqualTo(new Absent());
    assertThat(vessel("V1").getHomePort()).isEmpty();

    stepUntil(START.plusDays(7));
    assertThat(vessel("V1").getWhereabouts()).isEqualTo(
      new Docked(p2, START.plusDays(5))
    );
    assertThat(vessel("V1").getHomePort()).containsSame(p2);
  }

  @Test
  void aMissingHomePortCodeLeavesTheVesselWithoutOne() {
    startSimulation(
      """
      V1,Vee One,NA,CEN,2000-01-01,,1,a
      """
    );
    stepUntil(START.plusSeconds(1));

    assertThat(vessel("V1").getHomePort()).isEmpty();
    assertThat(vessel("V1").isPresent()).isFalse();
  }

  @Test
  void aLaterExitTakesTheVesselOutOfTheFleet() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,RET,2001-01-03,,1,a
      """
    );
    stepUntil(START.plusDays(2));
    assertThat(fleet.getVessel("V1")).isPresent();

    stepUntil(START.plusDays(3));
    assertThat(fleet.getVessel("V1")).isEmpty();
  }

  @Test
  void aChangeAboutAVesselNeverCreatedIsAnError() {
    startSimulation(
      """
      V9,Vee Nine,P1,MOD,2001-01-02,,0,x
      """
    );
    assertThatThrownBy(() ->
      stepUntil(START.plusDays(2))
    ).hasStackTraceContaining("V9");
  }

  @Test
  void aCreationOfAVesselThatExistsIsAnError() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,CHA,2001-01-02,,1,a
      """
    );
    assertThatThrownBy(() -> stepUntil(START.plusDays(2)))
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("already exists");
  }

  @Test
  void aVesselWhoseFirstRowIsNotACreationIsAnError() {
    assertThatThrownBy(() ->
      startSimulation(
        """
        V9,Vee Nine,P1,MOD,2000-01-01,,0,x
        """
      )
    ).hasStackTraceContaining("V9");
  }

  @Test
  void aCreationAfterAnExitByTheStartIsAnError() {
    assertThatThrownBy(() ->
      startSimulation(
        """
        V1,Vee One,P1,CEN,2000-01-01,,1,a
        V1,Vee One,P1,EXP,2000-03-01,,1,a
        V1,Vee One,P1,IMP,2000-06-01,,1,a
        """
      )
    )
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("2000-03-01");
  }

  @Test
  void aSecondCreationByTheStartIsAnError() {
    assertThatThrownBy(() ->
      startSimulation(
        """
        V1,Vee One,P1,CEN,2000-01-01,,1,a
        V1,Vee One,P1,CHA,2000-06-01,,1,a
        """
      )
    )
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("already exists");
  }

  @Test
  void aChangeAfterAnExitByTheStartIsAnError() {
    assertThatThrownBy(() ->
      startSimulation(
        """
        V1,Vee One,P1,CEN,2000-01-01,,1,a
        V1,Vee One,P1,EXP,2000-03-01,,1,a
        V1,Vee One,P1,MOD,2000-06-01,,2,a
        """
      )
    )
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("exited on 2000-03-01");
  }

  @Test
  void anUnchangedRowAfterAnExitBeforeTheStartIsAnError() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,DES,2000-06-01,,1,a
      V1,Vee One,P1,MOD,2001-01-02,,1,a
      """
    );

    assertThatThrownBy(() -> stepUntil(START.plusDays(2)))
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("exited on 2000-06-01");
  }

  @Test
  void anUnchangedRowAfterAnExitDuringTheRunIsAnError() {
    startSimulation(
      """
      V1,Vee One,P1,CEN,2000-01-01,,1,a
      V1,Vee One,P1,DES,2001-01-02,,1,a
      V1,Vee One,P1,MOD,2001-01-03,,1,a
      """
    );

    assertThatThrownBy(() -> stepUntil(START.plusDays(3)))
      .hasStackTraceContaining("V1")
      .hasStackTraceContaining("exited on 2001-01-02");
  }

  @Test
  void aRowWithNoValuesAboutAVesselNeverCreatedIsAnError() {
    startSimulation(
      """
      V9,NA,NA,MOD,2001-01-02,,NA,NA
      """
    );

    assertThatThrownBy(() -> stepUntil(START.plusDays(2)))
      .hasStackTraceContaining("V9")
      .hasStackTraceContaining("does not exist");
  }

  @Test
  void anUnknownEventCodeIsAnError() {
    assertThatThrownBy(() ->
      startSimulation(
        """
        V1,Vee One,P1,XYZ,2000-01-01,,1,a
        """
      )
    ).hasStackTraceContaining("XYZ");
  }

  @Test
  void onlyListedColumnsBecomeAttributes() {
    startSimulation(
      List.of("t1"),
      """
      V1,Vee One,P1,CEN,2001-01-01,,1,a
      """
    );
    stepUntil(START.plusSeconds(1));

    assertThat(vessel("V1").getAttributes()).containsExactly(entry("t1", 1));
    assertThat(vessel("V1").getHomePort()).containsSame(p1);
  }

  @Test
  void aRoleColumnIsAnAttributeOnlyIfListed() {
    startSimulation(
      List.of("place_of_registration", "event"),
      """
      V1,Vee One,P1,CEN,2001-01-01,,1,a
      """
    );
    stepUntil(START.plusSeconds(1));

    assertThat(vessel("V1").getAttributes()).containsExactly(
      entry("place_of_registration", "P1"),
      entry("event", "CEN")
    );
  }

  @Test
  void anEmptyAttributeListGivesVesselsNoAttributes() {
    startSimulation(
      List.of(),
      """
      V1,Vee One,P1,CEN,2001-01-01,,1,a
      V1,Vee Uno,P2,MOD,2001-01-03,,2,b
      """
    );
    stepUntil(START.plusDays(4));

    assertThat(vessel("V1").getAttributes()).isEmpty();
    assertThat(vessel("V1").getHomePort()).containsSame(p2);
  }

  @Test
  void aListedHomePortAttributeKeepsAnOutsideCodeAsSourceData() {
    startSimulation(
      List.of("place_of_registration"),
      """
      V1,Vee One,P3,CEN,2001-01-01,,1,a
      """
    );
    stepUntil(START.plusSeconds(1));

    assertThat(vessel("V1").getAttributes()).containsExactly(
      entry("place_of_registration", "P3")
    );
    assertThat(vessel("V1").getHomePort()).isEmpty();
  }

  @Test
  void aMissingRoleColumnIsAnErrorNamingIt() {
    assertThatThrownBy(() ->
      startSimulation(
        "start_date",
        List.of("t1"),
        "V1,Vee One,P1,CEN,2001-01-01,,1,a\n"
      )
    ).hasStackTraceContaining("start_date");
  }

  @Test
  void aMissingAttributeColumnIsAnErrorNamingIt() {
    assertThatThrownBy(() ->
      startSimulation(
        List.of("t1", "wingspan"),
        "V1,Vee One,P1,CEN,2001-01-01,,1,a\n"
      )
    ).hasStackTraceContaining("wingspan");
  }

  /** Only the format matters here, so there is no specification. */
  private String writtenRegister() {
    return new ScenarioWriter().write(
      Scenario.builder()
        .component(
          "vesselRegister",
          register(
            tableFromCsvString(COLUMNS),
            null,
            List.of("name_of_vessel", "t1")
          )
        )
        .build()
    );
  }

  @Test
  void theRegisterHoldsItsFormatDirectlyThroughAYamlRoundTrip() {
    final String written = writtenRegister();

    final var loaded = (VesselRegisterFactory) new ScenarioLoader()
      .load(written)
      .getComponents()
      .get("vesselRegister");

    assertThat(written)
      .doesNotContain("columns:")
      .doesNotContain("eventCodes:");
    assertThat(loaded.getVesselIdColumn()).isEqualTo("cfr");
    assertThat(loaded.getEventCodeColumn()).isEqualTo("event");
    assertThat(loaded.getEventDateColumn()).isEqualTo("event_start_date");
    assertThat(loaded.getHomePortCodeColumn()).isEqualTo(
      "place_of_registration"
    );
    assertThat(loaded.getAttributeColumns()).containsExactly(
      "name_of_vessel",
      "t1"
    );
    assertThat(loaded.getCreationCodes()).containsExactly(
      "CEN",
      "CST",
      "IMP",
      "CHA"
    );
    assertThat(loaded.getChangeCodes()).containsExactly("MOD");
    assertThat(loaded.getExitCodes()).containsExactly("DES", "EXP", "RET");
    assertThat(loaded).isEqualTo(
      register(
        tableFromCsvString(COLUMNS),
        null,
        List.of("name_of_vessel", "t1")
      )
    );
  }

  @Test
  void theHelperRejectsACodeInTwoListsNamingIt() {
    assertThatThrownBy(() ->
      register(
        tableFromCsvString(COLUMNS),
        null,
        "event_start_date",
        List.of(),
        List.of("CEN"),
        List.of("MOD"),
        List.of("MOD")
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("MOD")
      .hasMessageContaining("more than one list");
  }

  @Test
  void theHelperRejectsAnEmptyCreationList() {
    assertThatThrownBy(() ->
      register(
        tableFromCsvString(COLUMNS),
        null,
        "event_start_date",
        List.of(),
        List.of(),
        List.of("MOD"),
        List.of("DES")
      )
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("at least one creation code");
  }

  @Test
  void aCalibrationAddressIntoARegisterFieldResolvesAndDerives() {
    final Scenario scenario = Scenario.builder()
      .component(
        "vesselRegister",
        register(tableFromCsvString(COLUMNS), null, List.of())
      )
      .build();

    final var derived = scenario
      .with("vesselRegister.eventDateColumn", "start_date")
      .with("vesselRegister.exitCodes", List.of("GONE"))
      .component("vesselRegister", VesselRegisterFactory.class);

    assertThat(derived.getEventDateColumn()).isEqualTo("start_date");
    assertThat(derived.getExitCodes()).containsExactly("GONE");
    assertThatThrownBy(() ->
      scenario.with("vesselRegister.exitCodes", List.of("CEN"))
    ).hasStackTraceContaining("CEN");
    assertThatThrownBy(() ->
      scenario.with("vesselRegister.creationCodes", List.of())
    ).hasStackTraceContaining("at least one creation code");
  }

  @Test
  void aCodeRepeatedWithinOneListIsAccepted() {
    register(
      tableFromCsvString(COLUMNS),
      null,
      "event_start_date",
      List.of(),
      List.of("CEN", "CEN"),
      List.of(),
      List.of()
    );
  }

  @Test
  void aMissingColumnNameIsRejectedWhenBuilt() {
    assertThatThrownBy(() ->
      VesselRegisterFactory.builder().creationCodes(List.of("CEN")).build()
    ).isInstanceOf(NullPointerException.class);
  }

  @Test
  void aDerivedRegisterWithACodeInTwoListsFailsWhenBuilt() {
    final var register = register(tableFromCsvString(COLUMNS), null, List.of());

    assertThatThrownBy(() ->
      register.toBuilder().exitCodes(List.of("MOD")).build()
    ).hasMessageContaining("MOD");
    assertThatThrownBy(() ->
      register.toBuilder().clearCreationCodes().build()
    ).hasMessageContaining("at least one creation code");
  }

  @Test
  void yamlLoadingRejectsACodeInTwoLists() {
    final String written = writtenRegister();
    final String clashing = written.replace("DES", "MOD");
    assertThat(clashing).isNotEqualTo(written);

    assertThatThrownBy(() -> new ScenarioLoader().load(clashing))
      .hasStackTraceContaining("MOD")
      .hasStackTraceContaining("more than one list");
  }

  @Test
  void yamlLoadingRejectsAnEmptyCreationList() {
    final String written = writtenRegister();
    final String noCreation = written.replaceAll(
      "creationCodes: \\[[^\\]]*\\]",
      "creationCodes: []"
    );
    assertThat(noCreation).isNotEqualTo(written);

    assertThatThrownBy(() ->
      new ScenarioLoader().load(noCreation)
    ).hasStackTraceContaining("at least one creation code");
  }

  @AfterEach
  void tearDown() {
    if (simulation != null) {
      fleet = null;
      simulation.finish();
    }
  }
}
