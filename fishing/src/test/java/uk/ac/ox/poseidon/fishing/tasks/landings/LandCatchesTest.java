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

package uk.ac.ox.poseidon.fishing.tasks.landings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static tech.units.indriya.unit.Units.KILOGRAM;
import static uk.ac.ox.poseidon.core.Scope.resolve;
import static uk.ac.ox.poseidon.core.testing.GlobalFactory.globally;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task;
import java.lang.reflect.Field;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import org.joda.money.CurrencyUnit;
import org.joda.money.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.biology.biomass.Biomass;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.biology.species.Species;
import uk.ac.ox.poseidon.core.Components;
import uk.ac.ox.poseidon.core.Simulation;
import uk.ac.ox.poseidon.core.SimulationScope;
import uk.ac.ox.poseidon.core.events.EventManager;
import uk.ac.ox.poseidon.fishing.catches.CatchCategory;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.market.BiomassMarket;
import uk.ac.ox.poseidon.fishing.market.BiomassMarketFactory;
import uk.ac.ox.poseidon.fishing.market.Market;
import uk.ac.ox.poseidon.fishing.market.MarketGrid;
import uk.ac.ox.poseidon.fishing.market.Price;
import uk.ac.ox.poseidon.fishing.market.Sale;
import uk.ac.ox.poseidon.fishing.vessels.Trip;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;
import uk.ac.ox.poseidon.fishing.vessels.accounts.Account;
import uk.ac.ox.poseidon.fishing.vessels.holds.Hold;
import uk.ac.ox.poseidon.fishing.vessels.holds.StandardBiomassHold;
import uk.ac.ox.poseidon.geography.ports.Port;

class LandCatchesTest {

  private static final LocalDateTime DATE_TIME = LocalDateTime.of(
    2026,
    1,
    1,
    0,
    0
  );

  private final Simulation simulation = mock(Simulation.class);
  private final Hold hold = new StandardBiomassHold(
    bucket -> new CategorisedCatch(Map.of(CatchCategory.UNCATEGORISED, bucket)),
    100
  );
  private final Port homePort = mock(Port.class);
  private final Port otherPort = mock(Port.class);
  private final Market homePortMarket = mock(Market.class);
  private final Market otherPortMarket = mock(Market.class);
  private final MarketGrid marketGrid = mock(MarketGrid.class);
  private final Vessel vessel = mock(Vessel.class);
  private final Trip trip = mock(Trip.class);
  private final LandCatches landCatches = new LandCatches(
    () -> hold,
    (vessel, _) -> Duration.ZERO,
    () -> DATE_TIME,
    marketGrid
  );

  @BeforeEach
  void setUp() throws Exception {
    when(homePortMarket.getPort()).thenReturn(homePort);
    when(otherPortMarket.getPort()).thenReturn(otherPort);
    final Sale sale = mock(Sale.class);
    when(sale.summary()).thenReturn(
      Map.of(CurrencyUnit.EUR, Money.of(CurrencyUnit.EUR, 1))
    );
    when(homePortMarket.sellAll(any(), any(), any())).thenReturn(sale);
    when(otherPortMarket.sellAll(any(), any(), any())).thenReturn(sale);
    when(vessel.getHomePort()).thenReturn(Optional.of(homePort));
    when(trip.getAccount()).thenReturn(mock(Account.class));
    when(vessel.isDocked()).thenReturn(true);
    when(vessel.getPortDockedAt()).thenReturn(homePort);
    setTaskObject(landCatches, vessel);
    final Field tripField = LandCatches.class
      .getSuperclass()
      .getDeclaredField("trip");
    tripField.setAccessible(true);
    tripField.set(landCatches, trip);
  }

  @Test
  void sellsAtTheMarketOfThePortItIsDockedAt() {
    when(marketGrid.getMarket(homePort)).thenReturn(homePortMarket);

    landCatches.complete();

    verify(homePortMarket).sellAll(eq(vessel), any(), any());
  }

  @Test
  void sellsAwayFromItsHomePortAtThePortItIsDockedAt() {
    when(vessel.getPortDockedAt()).thenReturn(otherPort);
    when(marketGrid.getMarket(homePort)).thenReturn(homePortMarket);
    when(marketGrid.getMarket(otherPort)).thenReturn(otherPortMarket);

    landCatches.complete();

    verify(otherPortMarket).sellAll(eq(vessel), any(), any());
    verify(homePortMarket, never()).sellAll(any(), any(), any());
  }

  @Test
  void throwsWhenTheVesselIsNotDocked() {
    when(vessel.isDocked()).thenReturn(false);
    when(marketGrid.getMarket(homePort)).thenReturn(homePortMarket);

    assertThatThrownBy(landCatches::complete).isInstanceOf(
      IllegalStateException.class
    );
    verify(homePortMarket, never()).sellAll(any(), any(), any());
  }

  @Test
  void throwsWhenPartOfTheCatchHasNoPrice() {
    when(simulation.getFactoryComponents()).thenReturn(new Components());
    final EventManager eventManager = mock(EventManager.class);
    final BiomassMarket market = resolve(
      new BiomassMarketFactory(
        globally(homePort),
        "MARKET",
        "EUR",
        globally(eventManager)
      ),
      SimulationScope.of(simulation)
    ).get();
    when(marketGrid.getMarket(homePort)).thenReturn(market);
    final CatchCategory category = new CatchCategory("C");
    final Species pricedSpecies = new Species("S1", null, null);
    final Species unpricedSpecies = new Species("S2", null, null);
    market.setPrice(
      category,
      pricedSpecies,
      new Price(Money.of(CurrencyUnit.EUR, 2), KILOGRAM),
      DATE_TIME
    );
    final CategorisedCatch content = new CategorisedCatch(
      Map.of(
        category,
        Bucket.of(
          Map.of(
            pricedSpecies,
            Biomass.ofKg(10),
            unpricedSpecies,
            Biomass.ofKg(4)
          )
        )
      )
    );
    hold.addContent(content);

    assertThatThrownBy(landCatches::complete)
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContainingAll("MARKET", "S2", "4.0 kg", DATE_TIME.toString());
    verifyNoInteractions(eventManager, trip.getAccount());
    assertThat(hold.getContent()).isEqualTo(content);
  }

  private static void setTaskObject(final Task<?> task, final Object object)
    throws Exception {
    final BehaviorTree<Object> behaviorTree = new BehaviorTree<>();
    behaviorTree.setObject(object);
    final Field treeField = Task.class.getDeclaredField("tree");
    treeField.setAccessible(true);
    treeField.set(task, behaviorTree);
  }
}
