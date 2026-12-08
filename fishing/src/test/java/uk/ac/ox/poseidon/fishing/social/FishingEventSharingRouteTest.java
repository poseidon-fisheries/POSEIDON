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

package uk.ac.ox.poseidon.fishing.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;
import static uk.ac.ox.poseidon.core.schedule.Factories.scheduledByDateTime;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.core.time.Factories.dateTime;
import static uk.ac.ox.poseidon.core.time.Factories.days;
import static uk.ac.ox.poseidon.fishing.choices.Factories.catchesByCellPartitionedBy;
import static uk.ac.ox.poseidon.fishing.choices.Factories.exponentialMovingAverageOfBuckets;
import static uk.ac.ox.poseidon.fishing.choices.Factories.fishingActionRecorder;
import static uk.ac.ox.poseidon.fishing.choices.Factories.fishingCell;
import static uk.ac.ox.poseidon.fishing.choices.Factories.memoryBasedOptionValues;
import static uk.ac.ox.poseidon.fishing.choices.Factories.retainedCatch;
import static uk.ac.ox.poseidon.fishing.social.Factories.cliqueDynamics;
import static uk.ac.ox.poseidon.fishing.social.Factories.fishingActionSharer;
import static uk.ac.ox.poseidon.fishing.social.Factories.sharedFishingActionListener;
import static uk.ac.ox.poseidon.fishing.social.Factories.socialNetwork;
import static uk.ac.ox.poseidon.fishing.tasks.fishing.Factories.fishingEventAccumulator;
import static uk.ac.ox.poseidon.fishing.tasks.general.Factories.waitFor;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.fleet;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselEventListener;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselRegister;
import static uk.ac.ox.poseidon.fishing.vessels.Factories.vesselSpecification;
import static uk.ac.ox.poseidon.fishing.vessels.SpecificationFixtures.vesselComponentFactory;
import static uk.ac.ox.poseidon.fishing.vessels.TripFixtures.startFishingTrip;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.Factories.homePort;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.attributes.Factories.doubleAttribute;
import static uk.ac.ox.poseidon.fishing.vessels.reporters.attributes.Factories.stringAttribute;
import static uk.ac.ox.poseidon.io.tables.Factories.tableFromCsvString;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.HasAttributes;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.catches.disposition.Disposition;
import uk.ac.ox.poseidon.fishing.choices.MemoryEntries;
import uk.ac.ox.poseidon.fishing.choices.MemoryFactory;
import uk.ac.ox.poseidon.fishing.choices.UpdateRule;
import uk.ac.ox.poseidon.fishing.choices.Valuation;
import uk.ac.ox.poseidon.fishing.fields.VesselField;
import uk.ac.ox.poseidon.fishing.regulations.actions.ExtendedFishingAction;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingActionEvent;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingEventAccumulator;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingOutcome;
import uk.ac.ox.poseidon.fishing.vessels.Fleet;
import uk.ac.ox.poseidon.fishing.vessels.FleetFactory;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.engines.Engine;
import uk.ac.ox.poseidon.fishing.vessels.gears.Gear;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.geography.Coordinate;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.geography.grids.ModelGrid;
import uk.ac.ox.poseidon.geography.ports.Port;
import uk.ac.ox.poseidon.geography.ports.PortGrid;

/**
 * The complete route of a fishing event, wired as in NW Med: one base fleet
 * factory given both to the specification the register creates the vessels
 * from and to the social network, an own and a shared fishing event recorder per vessel on the
 * same memory, and real event managers from trip to vessel to simulation.
 */
class FishingEventSharingRouteTest {

  private static final double OWN_ALPHA = 0.5;
  private static final double SOCIAL_ALPHA = 0.25;
  private static final String VESSEL_REGISTER = """
  cfr,name_of_vessel,place_of_registration,event,event_start_date,gear,alpha
  A,Vessel A,P1,CEN,2001-01-01,PS,0.5
  B,Vessel B,P1,CEN,2001-01-01,PS,0.25
  """;

  private final Species species = new Species("S", null, "S");
  private final Coordinate coordinate = new Coordinate(1.5, 41.5);
  private final Cell cell = new Cell(3, 4);
  private final Port port = mock(Port.class);
  private final PortGrid portGrid = mock(PortGrid.class);
  private final ModelGrid modelGrid = mock(ModelGrid.class);
  private final VesselField vesselField = mock(VesselField.class);
  private final Gear gear = mock(Gear.class);
  private final Hold hold = mock(Hold.class);
  private final Engine engine = mock(Engine.class);
  private final Factory<? super AgentScope<Vessel>, Gear> gearComponent =
    vesselComponentFactory(_ -> gear);
  private final MemoryFactory<
    HasAttributes,
    HasAttributes,
    Cell,
    Bucket
  > vesselMemory = catchesByCellPartitionedBy(stringAttribute("gear"));
  private final FleetFactory baseFleet = fleet(
    globally(vesselField),
    globally(portGrid)
  );
  private final SocialNetworkFactory network = socialNetwork(baseFleet);
  private final EventSharerFactory<FishingActionEvent> fishingActionSharer =
    fishingActionSharer(network);

  private Simulation simulation;
  private SimulationScope<?> simulationScope;
  private Fleet fleet;

  @BeforeEach
  void stubMocks() {
    when(port.getCode()).thenReturn("P1");
    when(portGrid.getObject("P1")).thenReturn(Optional.of(port));
    when(modelGrid.toCell(coordinate)).thenReturn(cell);
    when(vesselField.getModelGrid()).thenReturn(modelGrid);
    when(portGrid.getCell(port)).thenReturn(cell);
    // Places each vessel where it is set, so that it starts docked at its
    // home port, on the cell.
    final Map<Vessel, Cell> cells = new HashMap<>();
    when(vesselField.setCell(any(), any())).thenAnswer(invocation -> {
      cells.put(invocation.getArgument(0), invocation.getArgument(1));
      return true;
    });
    when(vesselField.getCell(any())).thenAnswer(invocation ->
      cells.get(invocation.<Vessel>getArgument(0))
    );
  }

  private void startSimulation(
    final String vesselRegister,
    final boolean withSharing
  ) {
    startSimulation(
      vesselRegister,
      withSharing,
      exponentialMovingAverageOfBuckets(OWN_ALPHA),
      exponentialMovingAverageOfBuckets(SOCIAL_ALPHA)
    );
  }

  private void startSimulation(
    final String vesselRegister,
    final boolean withSharing,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends UpdateRule<? super Bucket, Bucket>
    > ownRule,
    final Factory<
      ? super AgentScope<Vessel>,
      ? extends UpdateRule<? super Bucket, Bucket>
    > sharedRule
  ) {
    final var vesselBehaviour = waitFor(constant(days(1)));
    final var holdComponent = vesselComponentFactory(_ -> hold);
    final var engineComponent = vesselComponentFactory(_ -> engine);
    final var vesselSpecification = withSharing
      ? vesselSpecification(
          baseFleet,
          vesselBehaviour,
          holdComponent,
          gearComponent,
          engineComponent,
          vesselEventListener(
            fishingActionRecorder(
              fishingCell(),
              retainedCatch(),
              vesselMemory,
              ownRule
            )
          ),
          sharedFishingActionListener(
            fishingActionRecorder(
              fishingCell(),
              retainedCatch(),
              vesselMemory,
              sharedRule
            ),
            fishingActionSharer
          )
        )
      : vesselSpecification(
          baseFleet,
          vesselBehaviour,
          holdComponent,
          gearComponent,
          engineComponent
        );
    final var scenario = Scenario.builder()
      .startingDateTime(dateTime(LocalDate.of(2000, 1, 1).atStartOfDay()))
      .component("fleet", baseFleet)
      .component(
        "vesselRegister",
        scheduledByDateTime(
          vesselRegister(
            tableFromCsvString(vesselRegister),
            vesselSpecification,
            "cfr",
            "event",
            "event_start_date",
            "place_of_registration",
            List.of("name_of_vessel", "place_of_registration", "gear", "alpha"),
            List.of("CEN", "CST", "IMP", "CHA"),
            List.of("MOD"),
            List.of("DES", "EXP", "RET")
          )
        )
      )
      .component("socialNetwork", network)
      .component(
        "cliqueDynamics",
        cliqueDynamics(network, List.of(homePort()), 5)
      )
      .component("fishingEventAccumulator", fishingEventAccumulator());
    if (withSharing) {
      scenario.component("fishingActionSharer", fishingActionSharer);
    }
    simulation = scenario.build().startNewSimulation();
    simulationScope = SimulationScope.of(simulation);
    fleet = simulation.getComponent(Fleet.class);
    simulation.step();
  }

  private Vessel vessel(final String id) {
    return fleet.getVessel(id).orElseThrow();
  }

  private AgentScope<Vessel> scopeOf(final Vessel vessel) {
    return AgentScope.of(simulationScope, vessel);
  }

  private void remember(final Vessel vessel, final double kg) {
    resolve(vesselMemory, scopeOf(vessel))
      .get()
      .forPartitionOf(vessel)
      .record(
        cell,
        Bucket.of(species, kg),
        now(),
        (remembered, observation, _) ->
          remembered.map(bucket -> bucket.add(observation)).orElse(observation)
      );
  }

  private Optional<Double> valueOfTheCellFor(final Vessel vessel) {
    return valueOfTheCell(
      resolve(vesselMemory, scopeOf(vessel)).get().forCurrentPartition()
    );
  }

  private Optional<Double> valueOfTheCell(
    final MemoryEntries<Cell, Bucket> entries
  ) {
    final Map<Cell, Bucket> contents = new HashMap<>();
    entries.forEachEntry(contents::put);
    return Optional.ofNullable(contents.get(cell)).map(bucket ->
      bucket.getKg(species)
    );
  }

  private LocalDateTime now() {
    return simulation.getTemporalSchedule().now();
  }

  /**
   * Broadcasts a fishing event on the trip's event manager, as {@code Fishing}
   * does.
   */
  private void fishingEvent(final Trip trip, final double kg) {
    final Vessel vessel = trip.getVessel();
    final ExtendedFishingAction action = new ExtendedFishingAction(
      vessel,
      now(),
      Duration.ofHours(1),
      coordinate,
      gear
    );
    final Bucket retained = Bucket.of(species, kg);
    trip
      .getEventManager()
      .broadcast(
        new FishingActionEvent(
          action,
          new FishingOutcome(
            retained,
            new Disposition(retained, Bucket.empty(), Bucket.empty())
          )
        )
      );
  }

  @Test
  void oneFishingEventIsAccountedOnceAndUpdatesTheSenderByItsOwnRuleAndTheReceiverBySocialRule() {
    startSimulation(VESSEL_REGISTER, true);
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    remember(a, 10);
    remember(b, 10);
    final Trip trip = startFishingTrip(a, cell, now());

    fishingEvent(trip, 20);

    assertThat(
      simulation.getComponent(FishingEventAccumulator.class).getEvents()
    ).hasSize(1);
    assertThat(valueOfTheCellFor(a)).contains(15.0);
    assertThat(valueOfTheCellFor(b)).contains(12.5);
  }

  @Test
  void aSharedObservationUpdatesTheReceiversMemoryByTheReceiversAlpha() {
    final var ruleReadingTheVesselsAlpha = exponentialMovingAverageOfBuckets(
      doubleAttribute("alpha")
    );
    startSimulation(
      VESSEL_REGISTER,
      true,
      ruleReadingTheVesselsAlpha,
      ruleReadingTheVesselsAlpha
    );
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    remember(a, 10);
    remember(b, 10);
    final Trip trip = startFishingTrip(a, cell, now());

    fishingEvent(trip, 20);

    assertThat(valueOfTheCellFor(a)).contains(10 * 0.5 + 20 * 0.5);
    assertThat(valueOfTheCellFor(b)).contains(10 * 0.75 + 20 * 0.25);
  }

  @Test
  void aFirstObservationOfACellIsStoredAsIsBySenderAndReceiver() {
    startSimulation(VESSEL_REGISTER, true);
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    final Trip trip = startFishingTrip(a, cell, now());

    fishingEvent(trip, 20);

    assertThat(valueOfTheCellFor(a)).contains(20.0);
    assertThat(valueOfTheCellFor(b)).contains(20.0);
  }

  @Test
  void aSharedTrawlCatchGoesIntoTheTrawlPartitionWhileThePurseSeinerPicksFromItsOwn() {
    startSimulation(
      """
      cfr,name_of_vessel,place_of_registration,event,event_start_date,gear,alpha
      A,Vessel A,P1,CEN,2001-01-01,OTB,0.5
      B,Vessel B,P1,CEN,2001-01-01,PS,0.25
      """,
      true
    );
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    final Trip trip = startFishingTrip(a, cell, now());
    final Valuation<Bucket> kgOfTheSpecies = () -> bucket ->
      bucket.getKg(species);
    final Map<Cell, Double> optionValuesOfB = new HashMap<>();
    remember(b, 5);

    fishingEvent(trip, 20);
    resolve(
      memoryBasedOptionValues(vesselMemory, globally(kgOfTheSpecies)),
      scopeOf(b)
    )
      .get()
      .forEachEntry(optionValuesOfB::put);

    final var memoryOfB = resolve(vesselMemory, scopeOf(b)).get();
    assertThat(valueOfTheCell(memoryOfB.forPartitionOf(a))).contains(20.0);
    assertThat(valueOfTheCell(memoryOfB.forCurrentPartition())).contains(5.0);
    assertThat(optionValuesOfB).containsExactly(Map.entry(cell, 5.0));
  }

  @Test
  void theNetworkAndItsDynamicsAreBuiltAtStartAndFormCliquesWithoutSharing() {
    startSimulation(VESSEL_REGISTER, false);
    final SocialNetwork socialNetwork = simulation.getComponent(
      SocialNetwork.class
    );
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");

    startFishingTrip(a, cell, now());

    assertThat(socialNetwork.getRecipients(a)).containsExactly(b);
    assertThat(socialNetwork.getRecipients(b)).containsExactly(a);
  }

  @Test
  void aVesselCreatedDuringTheRunJoinsACliqueAtItsFirstTripStart() {
    startSimulation(
      VESSEL_REGISTER +
        """
        C,Vessel C,P1,CEN,2001-01-05,PS,0.5
        """,
      true
    );
    final SocialNetwork socialNetwork = simulation.getComponent(
      SocialNetwork.class
    );
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    startFishingTrip(a, cell, now());
    assertThat(fleet.getVessel("C")).isEmpty();

    simulation.stepFor(Duration.ofDays(5));
    final Vessel c = vessel("C");
    startFishingTrip(c, cell, now());

    assertThat(socialNetwork.getRecipients(c)).containsExactlyInAnyOrder(a, b);
    assertThat(socialNetwork.getRecipients(a)).containsExactlyInAnyOrder(b, c);
  }

  @Test
  void anExitedVesselLeavesTheNetworkAndHearsNoMoreSharedFishingEvents() {
    startSimulation(
      VESSEL_REGISTER +
        """
        B,Vessel B,P1,DES,2001-01-05,PS,0.25
        """,
      true
    );
    final SocialNetwork socialNetwork = simulation.getComponent(
      SocialNetwork.class
    );
    final Vessel a = vessel("A");
    final Vessel b = vessel("B");
    final var memoryOfB = resolve(vesselMemory, scopeOf(b)).get();
    final Trip trip = startFishingTrip(a, cell, now());
    assertThat(socialNetwork.getRecipients(a)).containsExactly(b);

    simulation.stepFor(Duration.ofDays(6));
    assertThat(fleet.getVessel("B")).isEmpty();
    assertThat(socialNetwork.getRecipients(a)).isEmpty();
    assertThat(socialNetwork.getSources(a)).isEmpty();
    assertThat(socialNetwork.getRecipients(b)).isEmpty();

    // Tied by hand, past the network's own rule, so that only the sharer's
    // entry for B stands between A's fishing event and B's recorder
    socialNetwork.addTie(a, b);
    fishingEvent(trip, 20);

    assertThat(valueOfTheCell(memoryOfB.forCurrentPartition())).isEmpty();
  }

  @AfterEach
  void tearDown() {
    if (simulation != null) {
      fleet = null;
      simulation.finish();
    }
  }
}
