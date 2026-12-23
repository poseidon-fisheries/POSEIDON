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

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.Singular;
import lombok.ToString;

/**
 * Selects a component for each agent by following an attribute's value to an
 * entry. If the entry is another selector, that selector chooses by its own
 * attribute. A chain matches when it reaches a factory; an unlisted value
 * leaves the chain without a selection. The factory's component belongs to
 * the owner at its own level.
 *
 * @param <A> the type of agent selecting the component
 * @param <C> the type of component selected
 * @see Factories#selectedBy
 */
@Getter
@ToString(onlyExplicitlyIncluded = true)
@AllArgsConstructor
@Builder(toBuilder = true)
public final class ComponentSelector<
  A,
  C
> implements ComponentSource<AgentScope<? extends A>, C> {

  /** The attribute whose value chooses an entry. */
  @NonNull
  @ToString.Include
  private final String attribute;

  /** The sources for the listed values. */
  @NonNull
  @Singular
  private final ImmutableMap<
    String,
    ComponentSource<? super AgentScope<A>, ? extends C>
  > entries;

  /**
   * @param attributes the agent's attributes
   * @return whether following the entries for these attributes reaches a factory
   */
  public boolean hasEntryFor(final Map<String, ?> attributes) {
    return selectedFactory(attributes) != null;
  }

  /**
   * @param attributes attributes for which {@link #hasEntryFor} is false
   * @return the attribute without a matching entry: this selector's, or that of
   *         the innermost selector these attributes reach
   */
  String unmatchedAttribute(final Map<String, ?> attributes) {
    return entries.get(attributes.get(attribute)) instanceof
      final ComponentSelector<?, ?> nestedSelector
      ? nestedSelector.unmatchedAttribute(attributes)
      : attribute;
  }

  ComponentFactory<?, ?, ?> selectedFactory(final Map<String, ?> attributes) {
    return switch (entries.get(attributes.get(attribute))) {
      case null -> null;
      case final ComponentSelector<?, ?> selector -> selector.selectedFactory(
        attributes
      );
      case final ComponentFactory<?, ?, ?> factory -> factory;
      default -> throw new IllegalArgumentException(
        "Unknown component source in " + this
      );
    };
  }
}
