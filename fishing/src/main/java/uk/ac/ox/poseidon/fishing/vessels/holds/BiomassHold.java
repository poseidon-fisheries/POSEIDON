/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2025-2026, University of Oxford.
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

package uk.ac.ox.poseidon.fishing.vessels.holds;

import static com.google.common.base.Preconditions.checkState;

import java.util.function.Supplier;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import uk.ac.ox.poseidon.biology.buckets.Bucket;
import uk.ac.ox.poseidon.core.AgentScope;
import uk.ac.ox.poseidon.fishing.catches.CatchCategoriser;
import uk.ac.ox.poseidon.fishing.catches.CategorisedCatch;
import uk.ac.ox.poseidon.fishing.vessels.Vessel;

/**
 * A {@link Hold} base that sorts uncategorised content via
 * {@link #getCatchCategoriser()} and keeps the content in {@link #content}.
 * Subclasses supply {@link #getTotalCapacityInKg()}; additions exceeding it
 * beyond {@link #FULLNESS_TOLERANCE} are rejected without changing the content.
 */
@Getter
@RequiredArgsConstructor
public abstract class BiomassHold implements Hold {

  @Getter(AccessLevel.NONE)
  private final Supplier<? extends CatchCategoriser> catchCategoriser;

  /** The hold's current content. */
  protected CategorisedCatch content = CategorisedCatch.empty();

  /** @return the current categoriser for uncategorised content */
  public CatchCategoriser getCatchCategoriser() {
    return catchCategoriser.get();
  }

  /**
   * Sorts {@code uncategorisedCatch} via {@link #getCatchCategoriser()}, then
   * adds it.
   */
  @Override
  public void addContent(final Bucket uncategorisedCatch) {
    addContent(getCatchCategoriser().apply(uncategorisedCatch));
  }

  /**
   * Adds catch only if the resulting content fits within the relative margin.
   *
   * @throws IllegalStateException if the resulting content exceeds capacity
   */
  @Override
  public void addContent(final CategorisedCatch categorisedCatch) {
    final CategorisedCatch newContent = content.add(categorisedCatch);
    if (
      !(
        newContent.getTotalBiomassInKg() <=
        getTotalCapacityInKg() * (1 + FULLNESS_TOLERANCE)
      )
    ) {
      throw new IllegalStateException(
        "Cannot add %s kg to a hold containing %s kg with capacity %s kg; no sorting step fitted the catch to the free capacity.".formatted(
          categorisedCatch.getTotalBiomassInKg(),
          content.getTotalBiomassInKg(),
          getTotalCapacityInKg()
        )
      );
    }
    content = newContent;
  }

  /**
   * Makes the components of {@code scope} refuse to end while {@code hold} holds
   * catch: a component holding catch is never dropped, so it never needs to
   * hand its catch over.
   *
   * @throws IllegalStateException when the components end, if {@code hold} is not
   *                               empty, naming the vessel and the mass
   */
  static void refuseToEndWithCatch(
    final AgentScope<Vessel> scope,
    final Hold hold
  ) {
    scope.addTeardown(vessel ->
      checkState(
        hold.isEmpty(),
        "Vessel %s's hold still holds %s kg of catch",
        vessel,
        hold.getContent().getTotalBiomassInKg()
      )
    );
  }

  /** Empties {@link #content} and returns what was removed. */
  @Override
  public CategorisedCatch extractContent() {
    final CategorisedCatch removedContent = content;
    content = CategorisedCatch.empty();
    return removedContent;
  }
}
