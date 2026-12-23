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

package uk.ac.ox.poseidon.io;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import uk.ac.ox.poseidon.core.testing.FactoriesHelpers;

final class FactoriesHelpersTest {

  @TestFactory
  Stream<DynamicTest> everyHelperBuildsItsResult() throws IOException {
    // These parse their unit and class arguments when built: QuantityFromRowTest
    // covers them
    return FactoriesHelpers.everyHelperBuildsItsResult(
      "uk.ac.ox.poseidon.io",
      method ->
        List.of("quantityFromRow", "massFromRow", "speedFromRow").contains(
          method.getName()
        )
    );
  }

  @TestFactory
  Stream<DynamicTest> everyFactoryIsNamedAfterItsHelper() throws IOException {
    return FactoriesHelpers.everyFactoryIsNamedAfterItsHelper(
      "uk.ac.ox.poseidon.io"
    );
  }
}
