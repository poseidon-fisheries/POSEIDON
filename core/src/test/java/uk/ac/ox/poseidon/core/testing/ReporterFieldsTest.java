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
import static uk.ac.ox.poseidon.core.testing.ReporterFields.memberNamesHoldingReportersTakingNoInput;
import static uk.ac.ox.poseidon.core.testing.ReporterFields.reassignableFieldNames;

import java.util.List;
import org.junit.jupiter.api.Test;
import uk.ac.ox.poseidon.core.Reporter;
import uk.ac.ox.poseidon.core.functions.ContextProperty;

class ReporterFieldsTest {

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

  @Test
  void findsDirectListAndArrayOperandsAskedWithoutInput() {
    final String reporterClassName = DroppingReporter.class.getName();
    assertThat(
      memberNamesHoldingReportersTakingNoInput(DroppingReporter.class)
    ).containsExactlyInAnyOrder(
      reporterClassName + ": " + OperandHolder.class.getName() + ".operand",
      reporterClassName + ": " + reporterClassName + ".operands",
      reporterClassName + ": " + reporterClassName + ".operandArray"
    );
  }

  @Test
  void findsAnOperandInheritedFromAnInterface() {
    assertThat(
      memberNamesHoldingReportersTakingNoInput(
        ReporterWithInterfaceOperand.class
      )
    ).containsExactly(
      ReporterWithInterfaceOperand.class.getName() +
        ": " +
        InterfaceOperandHolder.class.getName() +
        ".OPERAND"
    );
  }

  @Test
  void allowsAReporterGivingAnOperandAValueOfItsOwn() {
    assertThat(
      memberNamesHoldingReportersTakingNoInput(ContextProperty.class)
    ).isEmpty();
  }

  @Test
  void allowsAReporterThatUsesItsInputAsContext() {
    assertThat(
      memberNamesHoldingReportersTakingNoInput(InputAsContextReporter.class)
    ).isEmpty();
  }

  private interface InterfaceOperandHolder {
    Reporter<Object, Void, Integer> OPERAND = (_, _) -> 1;
  }

  private static final class ReporterWithInterfaceOperand
    implements Reporter<Object, Object, Integer>, InterfaceOperandHolder
  {

    @Override
    public Integer apply(final Object context, final Object argument) {
      return OPERAND.apply(context, null);
    }
  }

  private static class OperandHolder<T> implements
    Reporter<Object, T, Integer> {

    private final Reporter<? super Object, ? super Void, Integer> operand = (
      _,
      _
    ) -> 1;

    @Override
    public Integer apply(final Object context, final T argument) {
      return operand.apply(context, null);
    }
  }

  private static final class DroppingReporter extends OperandHolder<Object> {

    private final List<? extends Reporter<Object, Void, Integer>> operands =
      List.of(new NoInputReporter());
    private final NoInputReporter[] operandArray = { new NoInputReporter() };

    @Override
    public Integer apply(final Object context, final Object argument) {
      return (
        super.apply(context, argument) +
        operands.getFirst().apply(context, null) +
        operandArray[0].apply(context, null)
      );
    }
  }

  private static final class NoInputReporter
    implements Reporter<Object, Void, Integer>
  {

    @Override
    public Integer apply(final Object context, final Void argument) {
      return 2;
    }
  }

  private static final class InputAsContextReporter
    implements Reporter<Object, String, Integer>
  {

    private final Reporter<String, ? super Void, Integer> length = (text, _) ->
      text.length();

    @Override
    public Integer apply(final Object context, final String text) {
      return length.apply(text, null);
    }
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
