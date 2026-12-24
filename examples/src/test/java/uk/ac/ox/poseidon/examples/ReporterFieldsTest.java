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

package uk.ac.ox.poseidon.examples;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.ac.ox.poseidon.core.testing.ReporterFields.reassignableFieldNames;
import static uk.ac.ox.poseidon.core.testing.ReporterFields.reporterClasses;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.utils.PrefixedId;
import uk.ac.ox.poseidon.fishing.vessels.reporters.CurrentCell;

/**
 * A reporter has nothing of its own, so every field of a reporter class is
 * {@code final}. This misses a {@code final} field holding something that
 * changes, such as a list or a counter. Only two such things are allowed: a
 * cache that never changes an answer, and something of the run that the
 * reporter is given as an input, like the sequence of ids in
 * {@link PrefixedId}.
 */
class ReporterFieldsTest {

  @Test
  void everyFieldOfAReporterIsFinal() throws IOException {
    assertThat(reassignableFieldNames("uk.ac.ox.poseidon")).isEmpty();
  }

  @Test
  void theReporterClassesAreFound() throws IOException {
    assertThat(reporterClasses("uk.ac.ox.poseidon")).contains(
      PrefixedId.class,
      CurrentCell.class
    );
  }

  @Test
  void aReassignableFieldIsFound() {
    assertThat(reassignableFieldNames(CountingReporter.class)).containsExactly(
      CountingReporter.class.getName() + ".count"
    );
  }

  @Test
  void anInheritedReassignableFieldIsFound() {
    assertThat(
      reassignableFieldNames(InheritingReporter.class)
    ).containsExactly(CountingReporter.class.getName() + ".count");
  }

  private static class CountingReporter
    implements Reporter<Object, Object, Integer>
  {

    private int count;

    @Override
    public Integer apply(final Object context, final Object argument) {
      count++;
      return count;
    }
  }

  private static final class InheritingReporter extends CountingReporter {}
}
