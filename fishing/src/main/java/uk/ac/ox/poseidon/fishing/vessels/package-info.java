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

/**
 * {@link uk.ac.ox.poseidon.fishing.vessels.Vessel}, the core fishing agent, and
 * {@link uk.ac.ox.poseidon.fishing.vessels.Fleet}, the set of vessels operating
 * out of a set of ports. A vessel is an {@link uk.ac.ox.poseidon.core.Agent},
 * whose {@link uk.ac.ox.poseidon.core.AgentScope} narrows factory resolution
 * to that vessel. Vessels are created by the
 * {@link uk.ac.ox.poseidon.fishing.vessels.VesselSpecification}, what a vessel
 * of the scenario is made of, when a source asks: a scripted one
 * ({@link uk.ac.ox.poseidon.fishing.vessels.CreateVesselsAtPort}) or a
 * vessel register table
 * ({@link uk.ac.ox.poseidon.fishing.vessels.VesselRegisterFactory}), whose
 * later rows change the vessels' attributes or make them exit, through the
 * fleet. Each component is built by a single factory
 * ({@link uk.ac.ox.poseidon.fishing.vessels.FactoryComponent}) or by the
 * factory its value of one vessel attribute selects
 * ({@link uk.ac.ox.poseidon.fishing.vessels.VaryingComponent}), which the
 * vessel picks anew whenever an attribute it reads changes.
 * A vessel's hold/gear/engine/behaviour/etc. live in sibling packages
 * ({@link uk.ac.ox.poseidon.fishing.vessels.holds},
 * {@link uk.ac.ox.poseidon.fishing.vessels.gears},
 * {@link uk.ac.ox.poseidon.fishing.vessels.engines},
 * {@link uk.ac.ox.poseidon.fishing.vessels.accounts},
 * {@link uk.ac.ox.poseidon.fishing.vessels.reporters}). See
 * {@link uk.ac.ox.poseidon.fishing.vessels.Factories} for this package's own
 * entry points.
 */
package uk.ac.ox.poseidon.fishing.vessels;
