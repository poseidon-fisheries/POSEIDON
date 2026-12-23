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

package uk.ac.ox.poseidon.fishing.tasks.decorators;

import static com.badlogic.gdx.ai.btree.Task.Status.CANCELLED;
import static com.badlogic.gdx.ai.btree.Task.Status.FAILED;
import static com.badlogic.gdx.ai.btree.Task.Status.RUNNING;
import static com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.Task.Status;
import com.badlogic.gdx.ai.btree.decorator.Invert;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.ac.ox.poseidon.core.Clock;

final class LoopDecoratorTest {

  private static final Clock CLOCK = () -> LocalDateTime.of(2000, 1, 1, 12, 0);
  private static final String AGENT_LABEL = "Deckhand";
  private static final String ZERO_TIME_MESSAGE =
    "At 2000-01-01T12:00, Deckhand's loop iteration finished without any task taking time.";

  private enum Loop {
    UNTIL_FAILURE(SUCCEEDED, FAILED),
    UNTIL_SUCCESS(FAILED, SUCCEEDED);

    private final Status continuingOutcome;
    private final Status terminatingOutcome;

    Loop(final Status continuingOutcome, final Status terminatingOutcome) {
      this.continuingOutcome = continuingOutcome;
      this.terminatingOutcome = terminatingOutcome;
    }

    AbstractLoopTask<Object> newLoop(
      final Clock clock,
      final String agentLabel
    ) {
      return this == UNTIL_FAILURE
        ? new RepeatUntilFailure<>(clock, agentLabel)
        : new RepeatUntilSuccess<>(clock, agentLabel);
    }

    AbstractLoopTask<Object> around(final Task<Object> child) {
      final var loop = newLoop(CLOCK, AGENT_LABEL);
      loop.addChild(child);
      return loop;
    }
  }

  private static final class ScriptedTask extends LeafTask<Object> {

    private final ArrayDeque<Status> outcomes;

    private ScriptedTask(final Status... outcomes) {
      this.outcomes = new ArrayDeque<>(List.of(outcomes));
    }

    @Override
    public Status execute() {
      return outcomes.remove();
    }

    @Override
    protected Task<Object> copyTo(final Task<Object> task) {
      throw new UnsupportedOperationException();
    }
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aFreshContinuingIterationMustTakeTime(final Loop loop) {
    final var tree = new BehaviorTree<>(
      loop.around(
        new ScriptedTask(loop.continuingOutcome, loop.terminatingOutcome)
      )
    );

    assertThatIllegalStateException()
      .isThrownBy(tree::step)
      .withMessage(ZERO_TIME_MESSAGE);
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aZeroTimeTerminatingIterationSucceedsAndHasStoppedWhenItReportsSuccess(
    final Loop loop
  ) {
    final var task = loop.around(new ScriptedTask(loop.terminatingOutcome));
    final var tree = new BehaviorTree<>(task);
    tree.addListener(
      new BehaviorTree.Listener<>() {
        @Override
        public void statusUpdated(
          final Task<Object> updatedTask,
          final Status previousStatus
        ) {
          if (updatedTask == task && task.getStatus() == SUCCEEDED) {
            assertThat(task.condition()).isFalse();
          }
        }

        @Override
        public void childAdded(final Task<Object> task, final int index) {}
      }
    );

    tree.step();

    assertThat(tree.getStatus()).isEqualTo(SUCCEEDED);
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aResumedIterationCanStartAnotherRunningIterationInTheSameStep(
    final Loop loop
  ) {
    final var child = new ScriptedTask(
      RUNNING,
      loop.continuingOutcome,
      RUNNING
    );
    final var tree = new BehaviorTree<>(loop.around(child));
    tree.step();

    tree.step();

    assertThat(tree.getStatus()).isEqualTo(RUNNING);
    assertThat(child.outcomes).isEmpty();
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aResumedIterationCanStartAZeroTimeTerminatingIterationInTheSameStep(
    final Loop loop
  ) {
    final var tree = new BehaviorTree<>(
      loop.around(
        new ScriptedTask(
          RUNNING,
          loop.continuingOutcome,
          loop.terminatingOutcome
        )
      )
    );
    tree.step();

    tree.step();

    assertThat(tree.getStatus()).isEqualTo(SUCCEEDED);
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aResumedIterationDoesNotGiveTimeToTheNextContinuingIteration(
    final Loop loop
  ) {
    final var child = new ScriptedTask(
      RUNNING,
      loop.continuingOutcome,
      loop.continuingOutcome,
      loop.terminatingOutcome
    );
    final var tree = new BehaviorTree<>(loop.around(child));
    tree.step();

    assertThatIllegalStateException()
      .isThrownBy(tree::step)
      .withMessage(ZERO_TIME_MESSAGE);
    assertThat(child.outcomes).containsExactly(loop.terminatingOutcome);
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aCancelledIterationDoesNotGiveTimeToTheNextContinuingIteration(
    final Loop loop
  ) {
    final var task = loop.around(
      new ScriptedTask(RUNNING, loop.continuingOutcome, loop.terminatingOutcome)
    );
    final var tree = new BehaviorTree<>(task);
    tree.step();

    task.cancel();

    assertThat(task.getStatus()).isEqualTo(CANCELLED);
    // Check the state left by cancel() before the tree calls start().
    assertThatIllegalStateException()
      .isThrownBy(task::run)
      .withMessage(ZERO_TIME_MESSAGE);
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void anInnerLoopThatRunsLetsTheOuterLoopContinue(final Loop loop) {
    final var innerChild = new ScriptedTask(RUNNING, SUCCEEDED, RUNNING);
    final var tree = treeWithInnerLoop(loop, innerChild);
    tree.step();

    tree.step();

    assertThat(tree.getStatus()).isEqualTo(RUNNING);
    assertThat(innerChild.outcomes).isEmpty();
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void anInnerLoopThatTerminatesWithoutTakingTimeDoesNotLetTheOuterLoopContinue(
    final Loop loop
  ) {
    final var tree = treeWithInnerLoop(loop, new ScriptedTask(SUCCEEDED));

    assertThatIllegalStateException()
      .isThrownBy(tree::step)
      .withMessage(ZERO_TIME_MESSAGE);
  }

  private static BehaviorTree<Object> treeWithInnerLoop(
    final Loop outerLoop,
    final ScriptedTask innerChild
  ) {
    final var innerLoop = Loop.UNTIL_SUCCESS.around(innerChild);
    final var outerChild =
      outerLoop.continuingOutcome == SUCCEEDED
        ? innerLoop
        : new Invert<>(innerLoop);
    return new BehaviorTree<>(outerLoop.around(outerChild));
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aLoopCannotBeCopied(final Loop loop) {
    final var task = loop.newLoop(CLOCK, AGENT_LABEL);
    final var copy = loop.newLoop(CLOCK, AGENT_LABEL);

    assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(
      () -> task.copyTo(copy)
    );
  }

  @ParameterizedTest
  @EnumSource(Loop.class)
  void aLoopRequiresAClockAndAgentLabel(final Loop loop) {
    assertThatNullPointerException().isThrownBy(() ->
      loop.newLoop(null, AGENT_LABEL)
    );
    assertThatNullPointerException().isThrownBy(() ->
      loop.newLoop(CLOCK, null)
    );
  }
}
