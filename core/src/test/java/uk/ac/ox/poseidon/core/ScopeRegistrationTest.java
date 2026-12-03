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

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;
import sim.engine.Steppable;
import uk.ac.ox.poseidon.core.events.Listener;

/**
 * A build registers a listener or a final process only through the protected
 * statics of the level class whose build scope fixes where it registers, so
 * the scopes' own registration methods are not public.
 */
class ScopeRegistrationTest {

  @Test
  void theScopesRegistrationMethodsAreNotPublic() throws NoSuchMethodException {
    for (final Method method : new Method[] {
      SimulationScope.class.getDeclaredMethod("addListener", Listener.class),
      SimulationScope.class.getDeclaredMethod(
        "addFinalProcess",
        Steppable.class
      ),
      AgentScope.class.getDeclaredMethod("addListener", Listener.class)
    }) {
      assertThat(Modifier.isPublic(method.getModifiers()))
        .as(method.toString())
        .isFalse();
    }
  }
}
