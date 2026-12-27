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

package uk.ac.ox.poseidon.fishing.tasks.branches;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static uk.ac.ox.poseidon.core.testing.GlobalReporterFactory.globalReporter;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.ac.ox.poseidon.fishing.vessels.MakeFishingTripFactory;
import uk.ac.ox.poseidon.fishing.vessels.MakeTripFactory;
import uk.ac.ox.poseidon.geography.grids.Cell;
import uk.ac.ox.poseidon.io.ScenarioLoader;

class BranchTaskFactoryTest {

  @Test
  void rejectsASequenceWithoutTasks() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> DoSequenceFactory.builder().build())
      .withMessage("DoSequenceFactory needs at least one task.");
  }

  @Test
  void rejectsAFallbackWithoutTasks() {
    assertThatIllegalArgumentException()
      .isThrownBy(() -> DoFallbackFactory.builder().build())
      .withMessage("DoFallbackFactory needs at least one task.");
  }

  @Test
  void rejectsATripWithoutTasks() {
    final var builder = MakeTripFactory.builder().initialDestinationSupplier(
      globalReporter((_, _) -> new Cell(1, 2))
    );

    assertThatIllegalArgumentException()
      .isThrownBy(builder::build)
      .withMessage("MakeTripFactory needs at least one task.");
  }

  @Test
  void rejectsAFishingTripWithoutTasks() {
    final var builder =
      MakeFishingTripFactory.builder().initialDestinationSupplier(
        globalReporter((_, _) -> new Cell(1, 2))
      );

    assertThatIllegalArgumentException()
      .isThrownBy(builder::build)
      .withMessage("MakeFishingTripFactory needs at least one task.");
  }

  static Stream<Arguments> emptyBranchesInYaml() {
    return Stream.of(
      DoSequenceFactory.class,
      DoFallbackFactory.class,
      MakeTripFactory.class,
      MakeFishingTripFactory.class
    ).flatMap(factoryClass ->
      Stream.of("{}", "{children: []}", "{children:}").map(properties ->
        arguments(factoryClass, properties)
      )
    );
  }

  @ParameterizedTest
  @MethodSource("emptyBranchesInYaml")
  void rejectsEmptyChildrenInYaml(
    final Class<?> factoryClass,
    final String properties
  ) {
    final String yaml = "components:%n  behaviour: !!%s %s%n".formatted(
      factoryClass.getName(),
      properties
    );

    assertThatThrownBy(() -> new ScenarioLoader().load(yaml))
      .hasRootCauseInstanceOf(IllegalArgumentException.class)
      .hasRootCauseMessage(
        factoryClass.getSimpleName() + " needs at least one task."
      );
  }
}
