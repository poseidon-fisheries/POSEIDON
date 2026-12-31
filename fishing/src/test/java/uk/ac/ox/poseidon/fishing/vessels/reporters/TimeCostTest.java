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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.FishingTrip;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

class TimeCostTest {

  private static final CurrencyUnit EUR = CurrencyUnit.of("EUR");

  @Test
  void chargesTheHourlyRateForTheTripBeingPriced() {
    final Vessel vessel = mock(Vessel.class);
    final Trip trip = mock(Trip.class);
    when(trip.getTotalTimeAtSea()).thenReturn(Duration.ofHours(14));
    final TimeCost<Trip> timeCost = new TimeCost<>(
      (_, pricedTrip) ->
        BigMoney.of(
          EUR,
          pricedTrip.getTotalTimeAtSea().toHours() >= 12 ? 10.0 : 5.0
        ),
      new TotalTimeAtSea()
    );

    assertThat(timeCost.apply(vessel, trip)).isEqualTo(Money.of(EUR, 140.0));
  }

  @Test
  void appliesTheContextVesselsRateToTheHoursOfTheTripsTime() {
    final Vessel vessel = mock(Vessel.class);
    when(vessel.getId()).thenReturn("context vessel");
    final Trip trip = mock(Trip.class);
    when(trip.getTotalTimeAtSea()).thenReturn(Duration.ofHours(3));

    final TimeCost<Trip> timeCost = new TimeCost<>(
      (contextVessel, _) ->
        BigMoney.of(
          EUR,
          "context vessel".equals(contextVessel.getId()) ? 10.0 : 20.0
        ),
      new TotalTimeAtSea()
    );

    assertThat(timeCost.apply(vessel, trip)).isEqualTo(Money.of(EUR, 30.0));
  }

  @Test
  void chargesTimeFishedWithoutTheTimeAtSea() {
    final Vessel vessel = mock(Vessel.class);
    final FishingTrip trip = mock(FishingTrip.class);
    when(trip.getTotalTimeAtSea()).thenReturn(Duration.ofHours(30));
    when(trip.getTotalTimeFished()).thenReturn(Duration.ofHours(10));

    final TimeCost<FishingTrip> timeCost = new TimeCost<>(
      (_, _) -> BigMoney.of(EUR, 2.0),
      new TotalTimeFished()
    );

    assertThat(timeCost.apply(vessel, trip)).isEqualTo(Money.of(EUR, 20.0));
  }

  @Test
  void roundsTheCostHalfEven() {
    final Vessel vessel = mock(Vessel.class);
    final Trip trip = mock(Trip.class);
    when(trip.getTotalTimeAtSea()).thenReturn(Duration.ofMinutes(30));

    final TimeCost<Trip> timeCost = new TimeCost<>(
      (_, _) -> BigMoney.of(EUR, 0.05),
      new TotalTimeAtSea()
    );

    assertThat(timeCost.apply(vessel, trip)).isEqualTo(Money.of(EUR, 0.02));
  }

  @Test
  void keepsSubCentHourlyRateUntilTheTripChargeIsRounded() {
    final Vessel vessel = mock(Vessel.class);
    final Trip trip = mock(Trip.class);
    when(trip.getTotalTimeAtSea()).thenReturn(Duration.ofHours(10));

    final TimeCost<Trip> timeCost = new TimeCost<>(
      (_, _) -> BigMoney.of(EUR, 94.0624),
      new TotalTimeAtSea()
    );

    assertThat(timeCost.apply(vessel, trip)).isEqualTo(Money.of(EUR, 940.62));
  }
}
