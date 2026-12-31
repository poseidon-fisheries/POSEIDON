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

package uk.ac.ox.poseidon.fishing.vessels.reporters;

import static uk.ac.ox.poseidon.core.Factories.clock;
import static uk.ac.ox.poseidon.core.providers.constant.Factories.constant;

import java.time.Duration;
import org.joda.money.BigMoney;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.ComponentSource;
import uk.ac.ox.poseidon.core.Factory;
import uk.ac.ox.poseidon.core.ReporterFactory;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.trips.LastFishingTripStart;
import uk.ac.ox.poseidon.fishing.vessels.FishingTrip;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.geography.ports.Port;

/**
 * Factories for reporters of a vessel, asked for the vessel as their context.
 * They read its state (its cell, trips, event managers), test it (whether it
 * is present, where it is) or derive a result from it (a property, a trip
 * cost).
 */
@SuppressWarnings("overloads")
public final class Factories {

  private Factories() {}

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentCell}
   * @see CurrentCell
   */
  public static CurrentCellFactory currentCell() {
    return new CurrentCellFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link HomePort}
   * @see HomePort
   */
  public static HomePortFactory homePort() {
    return new HomePortFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentTripDestination}
   * @see CurrentTripDestination
   */
  public static CurrentTripDestinationFactory currentTripDestination() {
    return new CurrentTripDestinationFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentTimeAtSea}
   * @see CurrentTimeAtSea
   */
  public static CurrentTimeAtSeaFactory currentTimeAtSea() {
    return new CurrentTimeAtSeaFactory(clock());
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentTripStartDateTime}
   * @see CurrentTripStartDateTime
   */
  public static CurrentTripStartDateTimeFactory currentTripStartDateTime() {
    return new CurrentTripStartDateTimeFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link VesselEventManager}
   * @see VesselEventManager
   */
  public static VesselEventManagerFactory vesselEventManager() {
    return new VesselEventManagerFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentTripEventManager}
   * @see CurrentTripEventManager
   */
  public static CurrentTripEventManagerFactory currentTripEventManager() {
    return new CurrentTripEventManagerFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link VesselIsPresent}
   * @see VesselIsPresent
   */
  public static VesselIsPresentFactory vesselIsPresent() {
    return new VesselIsPresentFactory();
  }

  /**
   * @param lastFishingTripStart the record of the vessel's last fishing trip
   *                             start, looked up on the vessel asked about
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link HasStartedFishingTripToday}
   * @see HasStartedFishingTripToday
   */
  public static HasStartedFishingTripTodayFactory hasStartedFishingTripToday(
    final ComponentSource<
      ? super AgentScope<Vessel>,
      ? extends LastFishingTripStart
    > lastFishingTripStart
  ) {
    return new HasStartedFishingTripTodayFactory(lastFishingTripStart, clock());
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link CurrentPortStayStartDateTime}
   * @see CurrentPortStayStartDateTime
   */
  public static CurrentPortStayStartDateTimeFactory currentPortStayStartDateTime() {
    return new CurrentPortStayStartDateTimeFactory();
  }

  /**
   * Asks for the port with the same vessel and input.
   *
   * @param port the port to test the vessel's docking against
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link VesselIsDockedAt}
   * @see VesselIsDockedAt
   */
  public static <T> VesselIsDockedAtFactory<T> vesselIsDockedAt(
    final ReporterFactory<? super Vessel, ? super T, Port> port
  ) {
    return new VesselIsDockedAtFactory<>(port);
  }

  /**
   * Asks for the proportion with the same vessel and input.
   *
   * @param hold       the hold to test, looked up on the vessel asked about
   * @param proportion the proportion of capacity, in (0, 1], that the vessel's
   *                   hold must have reached
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link VesselHoldIsFilledTo}
   * @see VesselHoldIsFilledTo
   */
  public static <T> VesselHoldIsFilledToFactory<T> vesselHoldIsFilledTo(
    final ComponentSource<? super AgentScope<Vessel>, ? extends Hold> hold,
    final ReporterFactory<? super Vessel, ? super T, Double> proportion
  ) {
    return new VesselHoldIsFilledToFactory<>(hold, proportion);
  }

  /**
   * @param hold       the hold to test, looked up on the vessel asked about
   * @param proportion the fixed proportion of its capacity, in (0, 1], that
   *                   the hold must have reached
   * @return the same as {@link #vesselHoldIsFilledTo(ComponentSource,
   *         ReporterFactory)}, over a constant {@code proportion}
   */
  public static VesselHoldIsFilledToFactory<Object> vesselHoldIsFilledTo(
    final ComponentSource<? super AgentScope<Vessel>, ? extends Hold> hold,
    final double proportion
  ) {
    return vesselHoldIsFilledTo(hold, constant(proportion));
  }

  /**
   * @param hold the hold to test, looked up on the vessel asked about
   * @return the same as {@link #vesselHoldIsFilledTo(ComponentSource, double)}
   *         at the whole capacity
   */
  public static VesselHoldIsFilledToFactory<Object> vesselHoldIsFull(
    final ComponentSource<? super AgentScope<Vessel>, ? extends Hold> hold
  ) {
    return vesselHoldIsFilledTo(hold, 1.0);
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link TotalTimeAtSea}
   * @see TotalTimeAtSea
   */
  public static TotalTimeAtSeaFactory totalTimeAtSea() {
    return new TotalTimeAtSeaFactory();
  }

  /**
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link TotalTimeFished}
   * @see TotalTimeFished
   */
  public static TotalTimeFishedFactory totalTimeFished() {
    return new TotalTimeFishedFactory();
  }

  /**
   * @param hourlyRate gives the cost of an hour for the vessel and trip
   * @param time       gives the time to price for the same vessel and finished
   *                   trip, such as {@link #totalTimeAtSea()}
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link TimeCost}, the cost of a finished trip's {@code time}
   * @see TimeCostFactory
   */
  public static <T extends Trip> TimeCostFactory<T> timeCost(
    final ReporterFactory<
      ? super Vessel,
      ? super T,
      ? extends BigMoney
    > hourlyRate,
    final ReporterFactory<? super Vessel, ? super T, ? extends Duration> time
  ) {
    return new TimeCostFactory<>(hourlyRate, time);
  }

  /**
   * @param hourlyRate gives the hourly cost at sea for the vessel and trip
   * @return the cost of a finished trip's {@linkplain #totalTimeAtSea() time at
   *         sea}, by {@link #timeCost}
   */
  public static TimeCostFactory<Trip> timeAtSeaCost(
    final ReporterFactory<
      ? super Vessel,
      ? super Trip,
      ? extends BigMoney
    > hourlyRate
  ) {
    return timeCost(hourlyRate, totalTimeAtSea());
  }

  /**
   * @param hourlyRate the cost of an hour at sea, the same for every vessel
   * @return the same as {@link #timeAtSeaCost(ReporterFactory)}, over a constant
   *         {@code hourlyRate}
   */
  public static TimeCostFactory<Trip> timeAtSeaCost(
    final Factory<? super SimulationScope, ? extends BigMoney> hourlyRate
  ) {
    return timeAtSeaCost(constant(hourlyRate));
  }

  /**
   * @param hourlyRate gives the hourly cost of fishing for the vessel and trip
   * @return the cost of a finished fishing trip's
   *         {@linkplain #totalTimeFished() time fished}, by {@link #timeCost}
   */
  public static TimeCostFactory<FishingTrip> timeFishedCost(
    final ReporterFactory<
      ? super Vessel,
      ? super FishingTrip,
      ? extends BigMoney
    > hourlyRate
  ) {
    return timeCost(hourlyRate, totalTimeFished());
  }

  /**
   * @param hourlyRate the cost of an hour fishing, the same for every vessel
   * @return the same as {@link #timeFishedCost(ReporterFactory)}, over a
   *         constant {@code hourlyRate}
   */
  public static TimeCostFactory<FishingTrip> timeFishedCost(
    final Factory<? super SimulationScope, ? extends BigMoney> hourlyRate
  ) {
    return timeFishedCost(constant(hourlyRate));
  }

  /**
   * @param propertyPath the dotted path of properties to follow from the
   *                     vessel, e.g. {@code "id"} for the vessel's id
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link uk.ac.ox.poseidon.core.functions.ContextProperty} of a vessel
   * @see VesselPropertyFactory
   */
  public static <R> VesselPropertyFactory<R> vesselProperty(
    final String propertyPath
  ) {
    return new VesselPropertyFactory<>(propertyPath);
  }

  /**
   * @param component    the component to read, looked up on the vessel asked
   *                     about
   * @param propertyPath the dotted path of properties to follow from the
   *                     component, e.g. {@code "availableCapacityInKg"} of a
   *                     hold
   * @return a {@link uk.ac.ox.poseidon.core.DerivedLevelFactory} for a
   *         {@link ComponentProperty} of a vessel
   * @see ComponentPropertyFactory
   */
  public static <R> ComponentPropertyFactory<R> componentProperty(
    final ComponentSource<? super AgentScope<Vessel>, ?> component,
    final String propertyPath
  ) {
    return new ComponentPropertyFactory<>(component, propertyPath);
  }
}
