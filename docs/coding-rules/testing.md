# Testing

Tests use JUnit 5 (`useJUnitPlatform()`), Mockito, Hegel (property-based
testing), and AssertJ for every assertion: never JUnit's `Assertions`.

- Mockito mocks use subclasses. Build real instances of final classes, including
  Lombok `@Value` classes. For ports, use `PortFixtures.testPort`.
- Pick the most specific AssertJ assertion for what the code promises. For a
  collection whose order the code does not promise, use
  `containsExactlyInAnyOrder`; `isEqualTo` against a `Set.of(...)` can end up
  checking iteration order, which turns a harmless change of order into a
  failure.
- Separate a test's phases with a blank line. Write no section-marker comments
  (`// Arrange`, `// Act`, `// Assert`, `// Given`, `// When`, `// Then`) and no
  comments that restate the next line (`// Assert the method returns true`).
- A property-based test states a rule that holds whatever the implementation:
  one that works out the expected answer with the code's own formula repeats its
  mistakes. Break the code on purpose and see the test fail before keeping it.
- Put a property's check in a plain method that takes ordinary values, and use
  Hegel only in its caller. Hegel is in beta, and changing library then means
  rewriting only the callers.
- Give every `doubles()` generator both bounds: without them, Hegel also
  generates NaN and infinities.
- `SimulationScope` and `AgentScope` hold their simulation and agent through
  `WeakReference`s. In tests, keep the mocked `Simulation` or `Vessel` in a
  field: one that only the scope references
  (`SimulationScope.of(mock(Simulation.class))`, or a local variable not used
  afterwards) can be garbage-collected mid-test, and the test then fails at
  random with a `NullPointerException`.
