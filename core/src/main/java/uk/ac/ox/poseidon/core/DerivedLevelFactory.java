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

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.google.common.reflect.TypeToken;
import java.beans.PropertyDescriptor;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * A {@link Factory} whose level is derived from its inputs. It takes their
 * narrowest level, or global if it has none. A context-level input, directly
 * or through other derived factories, keeps the asking scope. An input of
 * unknown level also keeps it.
 * <p>
 * Inputs are readable bean properties typed as component sources in the
 * factory's own scope parameter or a parameterised scope, including sources
 * in collections and map values. A source typed on a different,
 * non-parameterised scope class is a held child. Construction rejects
 * factory-holding properties whose shape discovery cannot traverse.
 * <p>
 * The scope parameter must be {@link Scope} or a type variable bounded by
 * {@code Scope} itself. A factory whose build needs a narrower scope
 * declares its level with a level base class.
 */
@NoArgsConstructor
@SuperBuilder(toBuilder = true)
public abstract class DerivedLevelFactory<
  S extends Scope,
  P
> extends ComponentFactory<S, S, P> {

  private static final ClassValue<List<Method>> INPUT_READ_METHODS =
    new ClassValue<>() {
      @Override
      protected List<Method> computeValue(final Class<?> factoryClass) {
        return findInputReadMethods(factoryClass);
      }
    };

  {
    INPUT_READ_METHODS.get(getClass());
  }

  // Read the inputs only after construction, once per factory.
  // Transient keeps these caches out of the scenario's properties.
  @SuppressWarnings("this-escape")
  private final transient Supplier<Class<? extends Scope>> inputLevel =
    Suppliers.memoize(() ->
      inputs()
        .map(DerivedLevelFactory::levelOf)
        .filter(Objects::nonNull)
        .reduce(DerivedLevelFactory::narrower)
        .orElse(null)
    );

  @SuppressWarnings("this-escape")
  private final transient Supplier<Boolean> requiresAskingScope =
    Suppliers.memoize(() ->
      inputs().anyMatch(input ->
        input instanceof final DerivedLevelFactory<?, ?> derived
          ? derived.requiresAskingScope.get()
          : input instanceof ContextLevelFactory ||
            !(
              input instanceof ComponentFactory ||
              input instanceof ComponentSelector
            )
      )
    );

  /**
   * @param factoryClass a derived factory class
   * @return the read methods of its properties that hold inputs
   * @throws IllegalStateException if the class declares a narrower scope or
   *                               an untraversable factory-holding property
   */
  public static List<Method> inputReadMethodsOf(
    final Class<? extends DerivedLevelFactory<?, ?>> factoryClass
  ) {
    return INPUT_READ_METHODS.get(factoryClass);
  }

  /**
   * @return the narrowest level of this factory's inputs, or global if it has
   *         none; at least the level of {@code scope} if an input needs the
   *         asking scope
   * @throws IllegalStateException if two inputs are at levels neither of
   *                               which is narrower than the other
   */
  @Override
  Class<? extends Scope> levelFor(final Scope scope) {
    final Class<? extends Scope> level = Objects.requireNonNullElse(
      inputLevel.get(),
      Scope.class
    );
    return requiresAskingScope.get()
      ? narrower(level, scope.getClass())
      : level;
  }

  /**
   * @throws UnsupportedOperationException always: a derived factory's level
   *                                       is derived from its inputs (see
   *                                       {@link #levelFor}), not declared
   */
  @Override
  protected Class<? extends Scope> scopeClass() {
    throw new UnsupportedOperationException(
      "Derived factories do not declare a level"
    );
  }

  private static Class<? extends Scope> levelOf(final Object input) {
    return switch (input) {
      case final DerivedLevelFactory<?, ?> derived -> derived.inputLevel.get();
      case ContextLevelFactory<?, ?> _ -> SimulationScope.class;
      case final ComponentFactory<?, ?, ?> declared -> declared.scopeClass();
      case ComponentSelector<?, ?> _ -> AgentScope.class;
      default -> null;
    };
  }

  private Stream<Object> inputs() {
    return INPUT_READ_METHODS.get(getClass())
      .stream()
      .map(this::read)
      .flatMap(DerivedLevelFactory::factoriesIn);
  }

  private Object read(final Method readMethod) {
    try {
      return readMethod.invoke(this);
    } catch (final IllegalAccessException | InvocationTargetException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Stream<Object> factoriesIn(final Object value) {
    return switch (value) {
      case null -> Stream.empty();
      case final Map<?, ?> map -> map
        .values()
        .stream()
        .flatMap(DerivedLevelFactory::factoriesIn);
      case final Collection<?> collection -> collection
        .stream()
        .flatMap(DerivedLevelFactory::factoriesIn);
      default -> Stream.of(value);
    };
  }

  private static Class<? extends Scope> narrower(
    final Class<? extends Scope> a,
    final Class<? extends Scope> b
  ) {
    checkState(
      a.isAssignableFrom(b) || b.isAssignableFrom(a),
      "Inputs at levels %s and %s, neither of which is narrower than the other",
      a.getSimpleName(),
      b.getSimpleName()
    );
    return a.isAssignableFrom(b) ? b : a;
  }

  private static List<Method> findInputReadMethods(
    final Class<?> factoryClass
  ) {
    final TypeToken<?> classType = TypeToken.of(factoryClass);
    final Type scopeVariable = classType
      .resolveType(DerivedLevelFactory.class.getTypeParameters()[0])
      .getType();
    checkState(
      scopeVariable == Scope.class ||
        (scopeVariable instanceof final TypeVariable<?> variable &&
          Arrays.equals(variable.getBounds(), new Type[] { Scope.class })),
      "%s declares derived scope %s. Use Scope or a type variable bounded " +
        "by Scope itself, or extend GlobalLevelFactory, SimulationLevelFactory, " +
        "AgentLevelFactory or ContextLevelFactory to declare a level.",
      factoryClass.getName(),
      scopeVariable.getTypeName()
    );
    return ReadableProperties.of(factoryClass)
      .stream()
      .filter(property -> {
        final Type type = classType
          .resolveType(genericReturnType(property.getReadMethod()))
          .getType();
        return switch (kindOf(type, scopeVariable)) {
          case INPUT -> true;
          case HELD, NOT_A_FACTORY -> false;
          case UNTRAVERSABLE -> throw new IllegalStateException(
            "Property " +
              property.getName() +
              " of " +
              factoryClass.getName() +
              " may hold a component source whose scope or location " +
              "cannot be determined by input discovery: " +
              type.getTypeName()
          );
        };
      })
      .map(PropertyDescriptor::getReadMethod)
      .toList();
  }

  // A public class inheriting a getter from a package-private one gets a
  // bridge method with an erased return type; the declared type is the
  // bridged method's.
  private static Type genericReturnType(final Method readMethod) {
    return Stream.<Class<?>>iterate(
      readMethod.getDeclaringClass(),
      Objects::nonNull,
      Class::getSuperclass
    )
      .flatMap(c -> Arrays.stream(c.getDeclaredMethods()))
      .filter(
        method ->
          method.getName().equals(readMethod.getName()) &&
          method.getParameterCount() == 0 &&
          !method.isBridge()
      )
      .findFirst()
      .orElse(readMethod)
      .getGenericReturnType();
  }

  private enum Kind {
    INPUT,
    HELD,
    UNTRAVERSABLE,
    NOT_A_FACTORY
  }

  @SuppressWarnings({ "rawtypes", "unchecked" })
  private static Kind kindOf(final Type type, final Type scopeVariable) {
    final TypeToken token = TypeToken.of(type);
    final Class<?> rawType = token.getRawType();
    final Kind kind;
    if (ComponentSource.class.isAssignableFrom(rawType)) {
      kind = scopeArgumentKind(
        token.getSupertype(ComponentSource.class).getType(),
        scopeVariable
      );
    } else if (Map.class.isAssignableFrom(rawType)) {
      final Type mapType = token.getSupertype(Map.class).getType();
      kind =
        mapType instanceof final ParameterizedType parameterized &&
        !mentionsComponentSource(
          parameterized.getActualTypeArguments()[0],
          new HashSet<>()
        )
          ? kindOf(parameterized.getActualTypeArguments()[1], scopeVariable)
          : Kind.UNTRAVERSABLE;
    } else if (Collection.class.isAssignableFrom(rawType)) {
      final Type collectionType = token
        .getSupertype(Collection.class)
        .getType();
      kind =
        collectionType instanceof final ParameterizedType parameterized
          ? kindOf(parameterized.getActualTypeArguments()[0], scopeVariable)
          : Kind.UNTRAVERSABLE;
    } else {
      kind = mentionsComponentSource(type, new HashSet<>())
        ? Kind.UNTRAVERSABLE
        : Kind.NOT_A_FACTORY;
    }
    return kind;
  }

  // Look through types that can name a source even when factoriesIn cannot
  // reach it. Track visited types because records and bounds can be recursive.
  private static boolean mentionsComponentSource(
    final Type type,
    final Set<Type> visitedTypes
  ) {
    return (
      visitedTypes.add(type) &&
      switch (type) {
        case final Class<?> clazz -> ComponentSource.class.isAssignableFrom(
          clazz
        ) ||
          (clazz.isArray() &&
            mentionsComponentSource(clazz.getComponentType(), visitedTypes)) ||
          (clazz.isRecord() &&
            Arrays.stream(clazz.getRecordComponents()).anyMatch(component ->
              mentionsComponentSource(component.getGenericType(), visitedTypes)
            ));
        case final ParameterizedType parameterized -> mentionsComponentSource(
          parameterized.getRawType(),
          visitedTypes
        ) ||
          Arrays.stream(parameterized.getActualTypeArguments()).anyMatch(
            argument -> mentionsComponentSource(argument, visitedTypes)
          );
        case final WildcardType wildcard -> Stream.concat(
          Arrays.stream(wildcard.getUpperBounds()),
          Arrays.stream(wildcard.getLowerBounds())
        ).anyMatch(bound -> mentionsComponentSource(bound, visitedTypes));
        case final GenericArrayType array -> mentionsComponentSource(
          array.getGenericComponentType(),
          visitedTypes
        );
        case final TypeVariable<?> variable -> Arrays.stream(
          variable.getBounds()
        ).anyMatch(bound -> mentionsComponentSource(bound, visitedTypes));
        default -> false;
      }
    );
  }

  private static Kind scopeArgumentKind(
    final Type factoryType,
    final Type scopeVariable
  ) {
    final Type scope = scopeIn(factoryType);
    final Kind kind;
    if (
      scopeVariable.equals(scope) ||
      (scope instanceof final ParameterizedType parameterized &&
        parameterized.getRawType() instanceof final Class<?> rawScopeClass &&
        Scope.class.isAssignableFrom(rawScopeClass))
    ) {
      kind = Kind.INPUT;
    } else if (
      scope instanceof final Class<?> scopeClass &&
      Scope.class.isAssignableFrom(scopeClass)
    ) {
      kind = Kind.HELD;
    } else {
      kind = Kind.UNTRAVERSABLE;
    }
    return kind;
  }

  /**
   * @return the scope argument of a factory type, or {@code null} if it has
   *         none, or has a wildcard without a single lower bound
   */
  private static Type scopeIn(final Type factoryType) {
    final Type scope;
    if (!(factoryType instanceof final ParameterizedType parameterized)) {
      scope = null;
    } else if (
      parameterized.getActualTypeArguments()[0] instanceof
        final WildcardType wildcard
    ) {
      scope =
        wildcard.getLowerBounds().length == 1
          ? wildcard.getLowerBounds()[0]
          : null;
    } else {
      scope = parameterized.getActualTypeArguments()[0];
    }
    return scope;
  }
}
