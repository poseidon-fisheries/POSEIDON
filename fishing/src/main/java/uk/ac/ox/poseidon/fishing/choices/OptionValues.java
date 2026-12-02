/*
 * POSEIDON: an agent-based model of fisheries
 * Copyright (c) 2024-2026, University of Oxford.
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

import it.unimi.dsi.fastutil.objects.ObjectDoubleBiConsumer;

/**
 * Visits the options its owner can value, each at most once, without
 * filtering eligibility. Values are doubles; absence means an option is not
 * visited. Option values are a component of the agent whose circumstances they
 * read, which their build binds. A visit reads those circumstances once, when
 * it begins, and retains no snapshot beyond the visit. Implementations must preserve a stable option order and allocate
 * nothing per option. Finding the best eligible option belongs to a picker.
 *
 * @param <O> the option type
 */
@FunctionalInterface
public interface OptionValues<O> {
  /**
   * @param consumer receives each option and its value during this visit
   */
  void forEachEntry(ObjectDoubleBiConsumer<? super O> consumer);
}
