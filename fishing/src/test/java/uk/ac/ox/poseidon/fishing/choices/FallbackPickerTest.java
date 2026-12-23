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

package uk.ac.ox.poseidon.fishing.choices;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FallbackPickerTest {

  @Test
  void triesPickersOnceInOrderAndStopsAfterAnAnswer() {
    final List<Integer> called = new ArrayList<>();
    final FallbackPicker<String> picker = new FallbackPicker<>(
      List.of(
        () -> {
          called.add(1);
          return Optional.empty();
        },
        () -> {
          called.add(2);
          return Optional.of("answer");
        },
        () -> {
          throw new AssertionError("called a later picker");
        }
      )
    );
    assertThat(picker.pick()).contains("answer");
    assertThat(called).containsExactly(1, 2);
  }

  @Test
  void noAnswerOrNoPickersGivesNoOption() {
    assertThat(new FallbackPicker<String>(List.of()).pick()).isEmpty();
    assertThat(
      new FallbackPicker<String>(
        List.of(Optional::empty, Optional::empty)
      ).pick()
    ).isEmpty();
  }
}
