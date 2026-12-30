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

package uk.ac.ox.poseidon.core.testing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static uk.ac.ox.poseidon.core.testing.ScenarioAddresses.addressOf;
import static uk.ac.ox.poseidon.core.testing.ScenarioAddresses.factoryAt;
import static uk.ac.ox.poseidon.core.time.Factories.startOf;
import static uk.ac.ox.poseidon.core.utils.Factories.listOf;
import static uk.ac.ox.poseidon.core.utils.Factories.object;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Scenario;
import uk.ac.ox.poseidon.core.utils.ListOfFactory;
import uk.ac.ox.poseidon.core.utils.ObjectFactory;

class ScenarioAddressesTest {

  private final ObjectFactory<Double> two = object(2.0);
  private final Scenario scenario = Scenario.builder()
    .startingDateTime(startOf(LocalDate.of(2000, 1, 1)))
    .components(Map.of("numbers", listOf(object(1.0), two)))
    .build();

  @Test
  void aNestedFactoryIsFoundAtAnAddressThatScenarioWithAccepts() {
    final String address = addressOf(scenario, two::equals);
    final ObjectFactory<Double> three = object(3.0);

    final Object found = factoryAt(scenario, address);
    final Object replaced = factoryAt(scenario.with(address, three), address);

    assertThat(address).isEqualTo("numbers.factories[1]");
    assertThat(found).isSameAs(two);
    assertThat(replaced).isSameAs(three);
  }

  @Test
  void aComponentIsFoundAtItsName() {
    final String address = addressOf(scenario, ListOfFactory.class::isInstance);

    final Object found = factoryAt(scenario, address);

    assertThat(address).isEqualTo("numbers");
    assertThat(found).isSameAs(scenario.getComponents().get("numbers"));
  }

  @Test
  void noMatchingFactoryIsRejected() {
    assertThatIllegalArgumentException().isThrownBy(() ->
      addressOf(scenario, object(4.0)::equals)
    );
  }
}
