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

import static lombok.AccessLevel.PACKAGE;

import it.unimi.dsi.fastutil.objects.ObjectDoubleBiConsumer;
import java.util.function.ToDoubleFunction;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/**
 * Subtracts its owner's cost once from each option the wrapped values visit.
 * Each visit begins one costing before visiting the wrapped values.
 * A known cost never supplies evidence for an otherwise absent option.
 * @param <O> the option type
 */
@RequiredArgsConstructor(access = PACKAGE)
public class NetOptionValues<O> implements OptionValues<O> {

  private final @NonNull OptionValues<O> optionValues;
  private final @NonNull Cost<? super O> cost;

  @Override
  public void forEachEntry(final ObjectDoubleBiConsumer<? super O> consumer) {
    final ToDoubleFunction<? super O> optionCosts =
      cost.forCurrentCircumstances();
    optionValues.forEachEntry((option, value) ->
      consumer.accept(option, value - optionCosts.applyAsDouble(option))
    );
  }
}
