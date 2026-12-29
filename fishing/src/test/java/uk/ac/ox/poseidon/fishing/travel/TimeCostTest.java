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

package uk.ac.ox.poseidon.fishing.travel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;
import static uk.ac.ox.poseidon.fishing.travel.Factories.timeCost;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.ToDoubleFunction;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.geography.grids.Cell;

class TimeCostTest {

  private static final CurrencyUnit EUR = CurrencyUnit.of("EUR");

  private final Cell ninetyMinutesAway = new Cell(90, 0);
  private final AtomicReference<BigMoney> hourlyCost = new AtomicReference<>(
    BigMoney.of(EUR, 10)
  );
  private final AtomicReference<Integer> minutesPerCell = new AtomicReference<>(
    1
  );
  private final TimeCost<Cell> timeCost = new TimeCost<>(
    cell -> Duration.ofMinutes((long) cell.getX() * minutesPerCell.get()),
    hourlyCost::get,
    "vessel A"
  );

  // Kept in fields: a scope holds its vessel weakly
  private final Vessel vessel = mock(Vessel.class);
  private final Vessel otherVessel = mock(Vessel.class);
  private final SimulationScope<?> simulationScope = mock(
    SimulationScope.class
  );

  @Test
  void multipliesTheHourlyCostByTheHoursTaken() {
    assertThat(
      timeCost.forCurrentCircumstances().applyAsDouble(ninetyMinutesAway)
    ).isEqualTo(15.0);
  }

  @Test
  void doesNotRoundToTheCurrencysMinorUnit() {
    hourlyCost.set(BigMoney.of(EUR, 10));

    assertThat(
      timeCost.forCurrentCircumstances().applyAsDouble(new Cell(1, 0))
    ).isEqualTo(10.0 / 60.0);
  }

  @Test
  void readsTheHourlyCostAtEachComparison() {
    final double costBefore = timeCost
      .forCurrentCircumstances()
      .applyAsDouble(ninetyMinutesAway);
    hourlyCost.set(BigMoney.of(EUR, 20));
    final double costAfter = timeCost
      .forCurrentCircumstances()
      .applyAsDouble(ninetyMinutesAway);

    assertThat(costBefore).isEqualTo(15.0);
    assertThat(costAfter).isEqualTo(30.0);
  }

  @Test
  void keepsTheHourlyCostReadForEveryCellCostedInTheComparison() {
    final ToDoubleFunction<Cell> cellCosts = timeCost.forCurrentCircumstances();
    hourlyCost.set(BigMoney.of(EUR, 20));

    assertThat(cellCosts.applyAsDouble(ninetyMinutesAway)).isEqualTo(15.0);
  }

  @Test
  void readsTheTravelTimeOfEachCellAsItIsCosted() {
    final ToDoubleFunction<Cell> cellCosts = timeCost.forCurrentCircumstances();
    minutesPerCell.set(2);

    assertThat(cellCosts.applyAsDouble(ninetyMinutesAway)).isEqualTo(30.0);
  }

  @Test
  void throwsWithoutAnHourlyCost() {
    hourlyCost.set(null);

    assertThatThrownBy(timeCost::forCurrentCircumstances)
      .isInstanceOf(NullPointerException.class)
      .hasMessage("vessel A has no hourly cost.");
  }

  @Test
  void eachVesselsCostReadsItsOwnTravelTimeAndHourlyCost() {
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(otherVessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getLabel()).thenReturn("vessel A");
    when(otherVessel.getLabel()).thenReturn("vessel B");
    final TimeCostFactory<Vessel, Cell> factory = timeCost(
      globalReporter((final Vessel travellingVessel, final Cell cell) ->
        travellingVessel == vessel
          ? Duration.ofMinutes(cell.getX())
          : Duration.ofMinutes(cell.getX() * 2L)
      ),
      globalReporter((final Vessel costedVessel, final Object argument) ->
        costedVessel == vessel ? BigMoney.of(EUR, 10) : BigMoney.of(EUR, 100)
      )
    );

    final TimeCost<Cell> costOfVessel = resolve(
      factory,
      AgentScope.of(simulationScope, vessel)
    ).get();
    final TimeCost<Cell> costOfOtherVessel = resolve(
      factory,
      AgentScope.of(simulationScope, otherVessel)
    ).get();

    assertThat(
      costOfVessel.forCurrentCircumstances().applyAsDouble(ninetyMinutesAway)
    ).isEqualTo(15.0);
    assertThat(
      costOfOtherVessel
        .forCurrentCircumstances()
        .applyAsDouble(ninetyMinutesAway)
    ).isEqualTo(300.0);
  }
}
