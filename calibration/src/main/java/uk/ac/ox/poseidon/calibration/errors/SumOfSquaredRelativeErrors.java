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

package uk.ac.ox.poseidon.calibration.errors;

import static com.google.common.base.Preconditions.checkArgument;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * A calibration error metric over the values of several runs of one candidate:
 * averages each target's values across the runs, then sums the squares of
 * {@code (target − mean) / target}. Every target counts the same, whatever its
 * size, and the averaging comes first so that a candidate is not rewarded for
 * making its runs alike. Only the targets' keys count: a value with no target
 * is ignored.
 *
 * @param <K> the type of key the target and simulated value maps are indexed by
 */
public class SumOfSquaredRelativeErrors<K> implements
  ToDoubleFunction<List<Map<K, Double>>> {

  private final Map<K, Double> targetValues;

  /**
   * @param targetValues the targets, in the order their errors are added up:
   *                     with an unordered map, the sum would depend on the
   *                     keys' hash codes
   * @throws IllegalArgumentException if there are no targets, or if a target
   *                                  value is {@code null}, zero,
   *                                  {@code NaN} or infinite: no error can be
   *                                  relative to it
   */
  public SumOfSquaredRelativeErrors(final Map<K, Double> targetValues) {
    checkArgument(!targetValues.isEmpty(), "There must be at least one target");
    final List<K> invalidKeys = targetValues
      .entrySet()
      .stream()
      .filter(
        entry ->
          entry.getValue() == null ||
          entry.getValue() == 0 ||
          !Double.isFinite(entry.getValue())
      )
      .map(Map.Entry::getKey)
      .toList();
    checkArgument(
      invalidKeys.isEmpty(),
      "Target values must be finite and not zero, but %s of %s are not: %s",
      invalidKeys.size(),
      targetValues.size(),
      invalidKeys
    );
    this.targetValues = Collections.unmodifiableMap(
      new LinkedHashMap<>(targetValues)
    );
  }

  /**
   * @param simulatedValuesByRun each run's simulated values, in an order that
   *                             is the same for every candidate
   * @return the sum of the squared relative errors of the runs' mean values
   * @throws IllegalArgumentException if a run has no value for a target, or
   *                                  one that is {@code NaN} or infinite
   */
  @Override
  public double applyAsDouble(final List<Map<K, Double>> simulatedValuesByRun) {
    return targetValues
      .entrySet()
      .stream()
      .mapToDouble(target -> {
        final double mean = simulatedValuesByRun
          .stream()
          .mapToDouble(simulatedValues -> {
            final Double simulatedValue = simulatedValues.get(target.getKey());
            checkArgument(
              simulatedValue != null,
              "A run has no value for the target %s",
              target.getKey()
            );
            checkArgument(
              Double.isFinite(simulatedValue),
              "A run's value for the target %s is not finite: %s",
              target.getKey(),
              simulatedValue
            );
            return simulatedValue;
          })
          .average()
          .orElseThrow();
        final double error = (target.getValue() - mean) / target.getValue();
        return error * error;
      })
      .sum();
  }
}
