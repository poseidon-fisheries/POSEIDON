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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tech.units.indriya.unit.Units.KILOGRAM;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.joda.money.BigMoney;
import org.joda.money.CurrencyUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.core.schedule.TemporalSchedule;
import uk.ac.ox.poseidon.core.testing.FactoryProducts;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.choices.EventRecorderFactory;
import uk.ac.ox.poseidon.fishing.fuel.FuelStations;
import uk.ac.ox.poseidon.fishing.fuel.FuelStationsFactory;
import uk.ac.ox.poseidon.fishing.market.BiomassMarketFactory;
import uk.ac.ox.poseidon.fishing.market.Markets;
import uk.ac.ox.poseidon.fishing.market.MarketsFactory;
import uk.ac.ox.poseidon.fishing.market.OneBiomassMarketPerPortFactory;
import uk.ac.ox.poseidon.fishing.market.Price;
import uk.ac.ox.poseidon.fishing.market.PriceFactory;
import uk.ac.ox.poseidon.fishing.market.PriceUpdatesFromTableFactory;
import uk.ac.ox.poseidon.fishing.market.UniformMarketPricesFactory;
import uk.ac.ox.poseidon.fishing.money.MoneyFactory;
import uk.ac.ox.poseidon.fishing.social.EventSharerFactory;
import uk.ac.ox.poseidon.fishing.tasks.fishing.FishingEventPropertyFactory;
import uk.ac.ox.poseidon.fishing.vessels.gears.FixedBiomassProportionGearFactory;
import uk.ac.ox.poseidon.fishing.vessels.gears.IndexedBiomassCatchabilityGearFactory;
import uk.ac.ox.poseidon.fishing.vessels.reporters.VesselPropertyFactory;
import uk.ac.ox.poseidon.geography.ports.Ports;

// In this package, not the module's root, because the test builds a
// AgentScope<Vessel>, whose constructor is package-private on purpose.
final class FactoryProductsTest {

  private static final Set<Class<?>> EXCLUDED = Set.of(
    // The currency code is parsed: a mock's "x" is not a currency.
    BiomassMarketFactory.class,
    MoneyFactory.class,
    OneBiomassMarketPerPortFactory.class,
    PriceFactory.class,
    // The event class is looked up by name: "x" is not an event class.
    EventRecorderFactory.class,
    EventSharerFactory.class,
    // The property path is resolved on a real class: it has no getter x.
    FishingEventPropertyFactory.class,
    VesselPropertyFactory.class,
    // The creation, change and exit codes must differ: a mock gives each "x".
    VesselRegisterFactory.class,
    // The port must be the one a mocked grid holds: it holds none.
    CreateVesselsAtPortFactory.class,
    // The minimum catch threshold must be positive, not a mock's 0.
    FixedBiomassProportionGearFactory.class,
    IndexedBiomassCatchabilityGearFactory.class,
    // The collection is constructed from a mocked list's stream, which returns
    // null.
    FuelStationsFactory.class,
    MarketsFactory.class,
    // Dedicated tests exercise price updates and initial prices with real markets.
    PriceUpdatesFromTableFactory.class,
    UniformMarketPricesFactory.class
  );

  private final Simulation simulation = mock(Simulation.class);
  private final Vessel vessel = mock(Vessel.class);

  @BeforeEach
  void stubSimulation() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    when(simulation.getEventManager()).thenReturn(mock(EventManager.class));
    final TemporalSchedule schedule = mock(TemporalSchedule.class);
    when(schedule.getStartingDateTime()).thenReturn(
      LocalDateTime.of(2026, 1, 1, 0, 0)
    );
    when(schedule.now()).thenReturn(LocalDateTime.of(2026, 1, 1, 0, 0));
    when(simulation.getTemporalSchedule()).thenReturn(schedule);
    when(vessel.getEventManager()).thenReturn(mock(EventManager.class));
    when(vessel.getFactoryComponents()).thenReturn(new Components());
    when(vessel.getLabel()).thenReturn("vessel");
  }

  @TestFactory
  Stream<DynamicTest> everyFactoryBuildsItsProduct() throws IOException {
    return FactoryProducts.everyFactoryBuildsItsProduct(
      "uk.ac.ox.poseidon.fishing",
      AgentScope.of(SimulationScope.of(simulation), vessel),
      clazz -> EXCLUDED.contains(clazz),
      Map.of(
        CatchCategory.class,
        new CatchCategory("C"),
        Price.class,
        new Price(BigMoney.of(CurrencyUnit.EUR, 1), KILOGRAM),
        Ports.class,
        new Ports(List.of()),
        Markets.class,
        new Markets(List.of()),
        FuelStations.class,
        new FuelStations(List.of())
      )
    );
  }
}
