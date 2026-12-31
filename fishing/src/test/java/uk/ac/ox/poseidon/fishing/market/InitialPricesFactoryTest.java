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

package uk.ac.ox.poseidon.fishing.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;
import static uk.ac.ox.poseidon.fishing.market.Factories.initialPrices;
import static uk.ac.ox.poseidon.fishing.market.Factories.marketPrices;
import static uk.ac.ox.poseidon.fishing.market.Factories.uniformMarketPrices;
import static uk.ac.ox.poseidon.geography.ports.PortFixtures.testPort;

import java.time.LocalDateTime;
import java.util.List;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.core.utils.IdSequence;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.io.ScenarioLoader;

class InitialPricesFactoryTest {

  private static final CatchCategory CATEGORY = new CatchCategory("C");
  private static final Species HKE = new Species("HKE", null, "Hake");

  private final Simulation simulation = mock(Simulation.class);
  private final TemporalSchedule schedule = mock(TemporalSchedule.class);

  @BeforeEach
  void setUp() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getTemporalSchedule()).thenReturn(schedule);
    when(schedule.now()).thenReturn(LocalDateTime.of(2026, 1, 1, 0, 0));
  }

  @Test
  void appliesMarketSpecificPricesWhenBuilt() {
    final BiomassMarket m1 = market("M1");
    final BiomassMarket m2 = market("M2");

    resolve(
      initialPrices(
        marketPrices(globally(m1), globally(List.of(entry(1.0)))),
        marketPrices(globally(m2), globally(List.of(entry(2.0))))
      ),
      scope()
    ).get();

    assertThat(amount(m1)).isEqualTo(1.0);
    assertThat(amount(m2)).isEqualTo(2.0);
  }

  @Test
  void appliesUniformPricesWhenBuilt() {
    final BiomassMarket m1 = market("M1");
    final BiomassMarket m2 = market("M2");
    final Markets markets = new Markets(List.of(m1, m2));

    final List<MarketPrice> applied = resolve(
      initialPrices(
        uniformMarketPrices(globally(markets), globally(List.of(entry(3.0))))
      ),
      scope()
    ).get();

    assertThat(applied).hasSize(2);
    assertThat(amount(m1)).isEqualTo(3.0);
    assertThat(amount(m2)).isEqualTo(3.0);
  }

  @Test
  void rejectsAMissingClockWhenLoadingTheScenario() {
    final String yaml = """
    components:
      initialPrices: !!uk.ac.ox.poseidon.fishing.market.InitialPricesFactory {}
    """;

    assertThatThrownBy(() ->
      new ScenarioLoader().load(yaml)
    ).hasRootCauseMessage("clock is marked non-null but is null");
  }

  private static PriceEntry entry(final double amount) {
    return new PriceEntry(
      CATEGORY,
      HKE,
      new Price(BigMoney.of(CurrencyUnit.of("EUR"), amount), KILOGRAM)
    );
  }

  private static double amount(final BiomassMarket market) {
    return market
      .getPrice(CATEGORY, HKE)
      .orElseThrow()
      .getAmount()
      .getAmount()
      .doubleValue();
  }

  private static BiomassMarket market(final String code) {
    return new BiomassMarket(
      testPort(code),
      code,
      CurrencyUnit.EUR,
      new IdSequence(code),
      mock(EventManager.class)
    );
  }

  private SimulationScope scope() {
    return SimulationScope.of(simulation);
  }
}
