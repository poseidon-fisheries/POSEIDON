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

package uk.ac.ox.poseidon.fishing.vessels.reporters.attributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.fishing.vessels.HasAttributes;

class StringAttributeTest {

  private final StringAttribute country = new StringAttribute(
    "country_of_registration"
  );

  private static HasAttributes withCountry(final Object value) {
    return () -> Map.of("country_of_registration", value);
  }

  @Test
  void readsAString() {
    assertThat(country.apply(withCountry("FRA"), null)).isEqualTo("FRA");
  }

  @Test
  void readsAnyOtherValueAsItsString() {
    assertThat(country.apply(withCountry(250), null)).isEqualTo("250");
  }

  @Test
  void throwsWhenTheAttributeIsAbsent() {
    assertThatThrownBy(() -> country.apply(Map::of, null))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("country_of_registration");
  }
}
