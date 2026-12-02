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

package uk.ac.ox.poseidon.core.functions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.ac.ox.poseidon.core.Scope.GLOBAL_SCOPE;
import static uk.ac.ox.poseidon.core.Scope.resolve;

import java.util.List;
import lombok.experimental.SuperBuilder;
import org.junit.jupiter.api.Test;

public class ObjectPropertyTest {

  @Test
  void asAMappingReadsTheThingMappedWhateverTheContext() {
    assertThat(
      new ObjectProperty<Outer, String>(Outer.class, "inner.code").apply(
        "any context",
        new Outer()
      )
    ).isEqualTo("code");
  }

  @Test
  void asAContextPropertyReadsTheContext() {
    assertThat(
      new ContextProperty<Outer, String>(Outer.class, "name").apply(
        new Outer(),
        null
      )
    ).isEqualTo("outer");
  }

  @Test
  void readsASingleProperty() {
    assertThat(
      new ObjectProperty<Outer, String>(Outer.class, "name").read(new Outer())
    ).isEqualTo("outer");
  }

  @Test
  void ignoresAnOverloadedGetterWithParameters() {
    assertThat(
      new ObjectProperty<Outer, String>(Outer.class, "label").read(new Outer())
    ).isEqualTo("label");
  }

  @Test
  void treatsAPropertyWithOnlyAParameterizedGetterAsUnknown() {
    assertThatThrownBy(() ->
      new ObjectProperty<Outer, String>(Outer.class, "sized")
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("No getter for property sized");
  }

  @Test
  void followsANestedPath() {
    assertThat(
      new ObjectProperty<Outer, String>(Outer.class, "inner.code").read(
        new Outer()
      )
    ).isEqualTo("code");
  }

  @Test
  void readsABooleanPropertyThroughItsIsGetter() {
    assertThat(
      new ObjectProperty<Outer, Boolean>(Outer.class, "active").read(
        new Outer()
      )
    ).isTrue();
  }

  @Test
  void refusesAPropertyWithBothAGetAndAnIsMethod() {
    assertThatThrownBy(() ->
      new ObjectProperty<Outer, Boolean>(Outer.class, "flag")
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("Both get and is getters for property flag");
  }

  @Test
  void asAFactoryBuildsAMappingFromItsPath() {
    final OuterProperty factory = OuterProperty.builder()
      .propertyPath("inner.code")
      .build();

    assertThat(
      resolve(factory, GLOBAL_SCOPE).get().apply("any", new Outer())
    ).isEqualTo("code");
  }

  @Test
  void asAReporterFactoryBuildsAValueFromItsPath() {
    final OuterContextProperty factory = OuterContextProperty.builder()
      .propertyPath("name")
      .build();

    assertThat(
      resolve(factory, GLOBAL_SCOPE).get().apply(new Outer(), null)
    ).isEqualTo("outer");
  }

  @Test
  void readsAGetterInheritedFromAnInterface() {
    assertThat(
      new ObjectProperty<Coded, String>(Coded.class, "code").read(new Inner())
    ).isEqualTo("code");
  }

  @Test
  void givesNullWhenTheLastPropertyIsNull() {
    assertThat(
      new ObjectProperty<Outer, String>(Outer.class, "inner.missingCode").read(
        new Outer()
      )
    ).isNull();
  }

  @Test
  void throwsWhenAPropertyPartWayAlongThePathIsNull() {
    final ObjectProperty<Outer, String> property = new ObjectProperty<>(
      Outer.class,
      "missingInner.code"
    );
    assertThatThrownBy(() -> property.read(new Outer()))
      .isInstanceOf(NullPointerException.class)
      .hasMessageContaining("missingInner");
  }

  @Test
  void throwsWhenTheObjectReadIsNull() {
    final ObjectProperty<Outer, String> property = new ObjectProperty<>(
      Outer.class,
      "inner.code"
    );
    assertThatThrownBy(() -> property.read(null))
      .isInstanceOf(NullPointerException.class)
      .hasMessageContaining("The object read");
  }

  @Test
  void throwsWhenBuiltWithAnUnknownProperty() {
    assertThatThrownBy(() ->
      new ObjectProperty<Outer, String>(Outer.class, "inner.colour")
    )
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("colour");
  }

  @Test
  void throwsWhenBuiltWithAnInvalidPropertyName() {
    for (final String path : List.of(
      "",
      ".",
      ".name",
      "name.",
      "inner..code",
      "inner code",
      "inner-code"
    )) {
      assertThatThrownBy(() ->
        new ObjectProperty<Outer, Object>(Outer.class, path)
      )
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Invalid property name")
        .hasMessageContaining("\"" + path + "\"");
    }
  }

  @Test
  void doesNotTakeAnIsGetterForANonBooleanProperty() {
    assertThatThrownBy(() ->
      new ObjectProperty<Outer, String>(Outer.class, "weird")
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void passesOnAGetterExceptionUnwrapped() {
    final ObjectProperty<Outer, String> property = new ObjectProperty<>(
      Outer.class,
      "broken"
    );
    assertThatThrownBy(() -> property.read(new Outer())).isExactlyInstanceOf(
      UnsupportedOperationException.class
    );
  }

  public interface Coded {
    String getCode();
  }

  public static class Inner implements Coded {

    @Override
    public String getCode() {
      return "code";
    }

    public String getMissingCode() {
      return null;
    }
  }

  public static class Outer {

    public String getName() {
      return "outer";
    }

    public Inner getInner() {
      return new Inner();
    }

    public Inner getMissingInner() {
      return null;
    }

    public boolean getFlag() {
      return false;
    }

    public boolean isFlag() {
      return true;
    }

    public boolean isActive() {
      return true;
    }

    public String getLabel() {
      return "label";
    }

    @SuppressWarnings("unused")
    public String getLabel(final String ignored) {
      return "overloaded";
    }

    @SuppressWarnings("unused")
    public String getSized(final int index) {
      return "sized" + index;
    }

    public String isWeird() {
      return "weird";
    }

    public String getBroken() {
      throw new UnsupportedOperationException();
    }
  }

  @SuperBuilder
  public static class OuterProperty
    extends ObjectPropertyFactory<Outer, String>
  {

    @Override
    protected Class<Outer> rootClass() {
      return Outer.class;
    }
  }

  @SuperBuilder
  public static class OuterContextProperty
    extends ContextPropertyFactory<Outer, String>
  {

    @Override
    protected Class<Outer> rootClass() {
      return Outer.class;
    }
  }
}
