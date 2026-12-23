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

package uk.ac.ox.poseidon.core;

import static com.google.common.base.Preconditions.checkState;
import static uk.ac.ox.poseidon.core.ComponentFactory.checkSelectionRead;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

/**
 * The components built for one owner, keyed by the identity of their factory
 * or selector. Two distinct sources have separate entries even if the sources
 * are equal. The owner's components end together. Teardowns
 * run in reverse registration order, and subsequent access fails.
 *
 * <p>A {@code Components} is used by one thread at a time: the simulation that owns it, or
 * that holds its owner, is built and stepped by one thread. A factory's own
 * one, which holds its product when it is global, is locked by that factory.
 */
public final class Components {

  private final Map<ComponentSource<?, ?>, Object> components =
    new IdentityHashMap<>();
  private final List<Selection<?>> selections = new ArrayList<>();
  private final Deque<Runnable> teardowns = new ArrayDeque<>();
  private boolean ended;

  /**
   * @param factory the factory whose product to look for
   * @return whether {@code factory}'s product is in this {@code Components}
   * @throws IllegalStateException if this {@code Components} has ended
   */
  boolean contains(final Factory<?, ?> factory) {
    checkNotEnded();
    return components.containsKey(factory);
  }

  /**
   * @param factory the factory whose product to return
   * @return {@code factory}'s product, which only {@code factory} can have put
   *         here
   * @throws IllegalStateException if this {@code Components} has ended
   */
  @SuppressWarnings("unchecked")
  <P> P get(final Factory<?, P> factory) {
    checkNotEnded();
    return (P) components.get(factory);
  }

  /**
   * @param factory the factory that built {@code product}
   * @param product what {@code factory} built for this {@code Components}'s owner
   * @throws IllegalStateException if this {@code Components} has ended
   */
  <P> void put(final Factory<?, P> factory, final P product) {
    checkNotEnded();
    components.put(factory, product);
  }

  @SuppressWarnings("unchecked")
  <C> Supplier<C> resolveSelection(
    final ComponentSelector<?, ? extends C> selector,
    final AgentScope<?> scope
  ) {
    checkNotEnded();
    Selection<C> selection = (Selection<C>) components.get(selector);
    if (selection == null) {
      selection = new Selection<>(selector, scope);
      selection.update();
      components.put(selector, selection);
      selections.add(selection);
    }
    return selection;
  }

  /**
   * Finds the component this owner already has from a source, and builds
   * nothing.
   *
   * @param source the source of the component
   * @return the component held for a factory, or the one currently selected by
   *         a selector; {@code null} if this owner has never resolved
   *         {@code source}
   * @throws IllegalStateException if this {@code Components} has ended, or if
   *                               {@code source} is a selector without a
   *                               current selection
   */
  @SuppressWarnings("unchecked")
  <C> C getCurrentComponent(final ComponentSource<?, ? extends C> source) {
    checkNotEnded();
    final Object componentOrSelection = components.get(source);
    return (C) (
      source instanceof ComponentSelector && componentOrSelection != null
        ? ((Selection<?>) componentOrSelection).get()
        : componentOrSelection
    );
  }

  void reselect() {
    checkNotEnded();
    // A newly built component may resolve another selector. That selector
    // already follows the latest attributes when it is first resolved.
    final int count = selections.size();
    for (int i = 0; i < count; i++) {
      selections.get(i).update();
    }
  }

  @RequiredArgsConstructor
  private final class Selection<C> implements Supplier<C> {

    private final ComponentSelector<?, ? extends C> selector;
    private final AgentScope<?> scope;
    private C component;
    // The attribute that no entry matched, and its value
    private String unmatchedAttributeAndValue;

    // AgentScope takes its context type only in argument positions. Every
    // entry in the chain can build for this agent.
    @SuppressWarnings("unchecked")
    private void update() {
      final Map<String, Object> attributes = scope.getAttributes();
      final var factory = (ComponentFactory<
        Scope,
        ?,
        ? extends C
      >) selector.selectedFactory(attributes);
      if (factory == null) {
        component = null;
        final String attribute = selector.unmatchedAttribute(attributes);
        unmatchedAttributeAndValue =
          attribute + " = " + attributes.get(attribute);
      } else {
        component = factory.get(scope);
      }
    }

    @Override
    public C get() {
      checkSelectionRead(selector);
      final C selection = component;
      if (selection == null) {
        checkNotEnded();
        throw new IllegalStateException(
          "%s has no selection for %s with attribute %s".formatted(
            scope.getAgentLabel(),
            selector,
            unmatchedAttributeAndValue
          )
        );
      }
      return selection;
    }
  }

  /**
   * @param teardown takes back a registration made for one of this {@code Components}'s
   *                 products, when this {@code Components} ends
   * @throws IllegalStateException if this {@code Components} has ended
   */
  void addTeardown(final Runnable teardown) {
    checkNotEnded();
    teardowns.push(teardown);
  }

  /**
   * Runs this {@code Components}'s teardowns, the last added first, then drops its
   * products. Every later use of this {@code Components} throws.
   *
   * @throws IllegalStateException if this {@code Components} has already ended
   */
  public void end() {
    checkNotEnded();
    while (!teardowns.isEmpty()) {
      teardowns.pop().run();
    }
    components.clear();
    selections.forEach(selection -> selection.component = null);
    selections.clear();
    ended = true;
  }

  private void checkNotEnded() {
    checkState(!ended, "These components have ended.");
  }
}
