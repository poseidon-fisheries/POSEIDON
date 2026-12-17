# Code style

## `final`

Mark everything that can be `final` as `final`: local variables,
method/constructor parameters, and caught exceptions
(`catch (final IOException e)`, `try (final SomeResource r = ...)`). The one
common exception is a counting `for` loop's own variable
(`for (int i = 0; ...; i++)`).

## Formatting

Formatting is Prettier's, applied by `./gradlew spotlessApply`: Java with
prettier-plugin-java (options in `.prettierrc`), Markdown wrapped at 80 columns
(options in the Spotless `markdown` block).

- Prettier leaves comments as they are: wrap them by hand within 80 columns.
- It moves a comment placed at the start of a lambda body down the method chain,
  so put such a comment above the call that takes the lambda.
- SURIMI-POSEIDON duplicates this setup: `.prettierrc`, `package.json`, the
  Spotless block and license header in `build.gradle.kts`, the
  `nodejs`/`node-gradle`/`spotless` versions in `libs.versions.toml`, the
  Node.js repository in `settings.gradle.kts`, and the `buildscript` block in
  `build.gradle.kts` that pins node-gradle's Jackson 2 with the `jackson2`
  version. The `checkstyle` version in `libs.versions.toml` is duplicated too.
  Change both repos together.

### Optional local setup

Gradle downloads Node.js itself, so formatting needs no local install. Beyond
that:

- Format on save in IntelliJ: run `npm install` once, then enable Settings →
  Languages & Frameworks → JavaScript → Prettier with "Run on save" and
  `**/*.java` in "Run for files".
- Check formatting before each push: `./gradlew spotlessInstallGitPrePushHook`.
  Spotless can't install it when POSEIDON is checked out as a submodule; there,
  write an executable `$(git rev-parse --git-path hooks)/pre-push` containing
  `#!/bin/sh` and `exec ./gradlew spotlessCheck`.
- Skip reformatting commits in `git blame`:
  `git config blame.ignoreRevsFile .git-blame-ignore-revs`. Git then refuses to
  blame on checkouts without that file (commits from before it was added);
  there, pass `--ignore-revs-file .git-blame-ignore-revs` to `git blame`
  instead.

## Checkstyle

Checkstyle (`config/checkstyle/checkstyle.xml`) fails the build on any
violation. The checks code most often trips:

- a public type, method or constructor in main code without Javadoc (getters,
  setters, overrides and tag-only comments pass);
- a non-final parameter, local or uninheritable class;
- a utility class without a private constructor;
- an unused local;
- an empty catch whose variable is not named `ignored`;
- a boolean expression that can be simplified;
- more than one `return` (see [Single exit](#single-exit)).

## Lambdas and scenario classes

For local callbacks, prefer lambdas to anonymous classes and method references
to lambdas. Factory products follow the concrete-product rule in
[architecture.md](architecture.md#factory-class-shape). For a `Listener` used as
a local callback, which has two abstract methods, use
`new SimpleListener<>(EventClass.class, consumer)`.

Scenario classes (such as `PeterSnapperScenario`, or `NorthwesternMedScenario`
in SURIMI-POSEIDON) are the exception: they stay readable for people new to
Java, with no method references or other clever tricks; safety nets belong in
tests, not in call-site syntax. Every local is declared `final var`, so a
scenario reads as a list of named parts, not a list of types. Checkstyle fails
the build on any other local in a scenario class (a `*Scenario` class other than
`Scenario`).

A local with an explicit type, such as
`final ComponentPropertyFactory<Duration> x = componentProperty(…)`, is a helper
fault. `var` fails or infers `Object` when a helper's type parameter appears
only in its return type, which leaves it unbound. Fix the helper so its
arguments or its name fix the type (as `exponentialMovingAverageCellValues`
does), then declare the local `final var`.

Mechanism (wrapping, scoping, readers) belongs in factories and framework code,
never on the scenario author. Judge a factory helper by how its call site reads
to a novice: plain calls with strings and simple values
(`vesselProperty("gear.code")`) beat method references (`Vessel::getGear`), even
when the clever version buys compile-time safety, and a call site that needs
type witnesses is not simple. Put the safety net in a test that builds the
scenario.

## Expression readability

When writing or reviewing Java, read each changed expression as an explanation
of the operation. Ask whether it mixes distinct steps. When an argument contains
a separate lookup, validation or failure path that interrupts that explanation,
consider resolving it into a named local first. Extract it when the name and
separation make the operation easier to follow; assess the meaning rather than
counting nesting levels. Scenario composition retains its nested-helper rule in
`architecture.md`.

## Yes/no inputs

A component's yes/no input is a `Function` or `Reporter` with a `Boolean`
result, the shape the predicate combinators (`condition`, `allOf`, `anyOf`,
`not`) build. See
[architecture.md](architecture.md#live-parameters-with-a-plain-value-overload)
for contextualising it.

## `Factories` helper names

Name a `Factories` helper after the class its factory builds, in lowerCamelCase
(`GreedyPicker` → `greedyPicker`), and return that class, so that tests can
reach its getters and `toBuilder()`. A helper may deviate only for a stated
reason, such as `epsilonGreedyDestination`, a specialised helper that spares
scenarios type witnesses; deviations are the exception, not the rule. A helper
named after a role rather than its class (`neighbourhoodGridExplorer` building a
`NeighbourhoodCellPicker`) is a mismatch to fix.

## Streams

Lean towards streams rather than loops and Guava's collection views
(`Maps.transformValues`, `Lists.transform`): build an immutable map with
`collect(toImmutableMap(...))`, for instance, rather than
`ImmutableMap.copyOf(Maps.transformValues(...))`, and build a value rather than
accumulating into a mutable one. This is a preference, not a rule. A loop is
fine where it reads better: filling or transposing an array by index, a state
machine such as a character scanner, or a cursor API like StAX. If a stream
needs nested `IntStream`s or index arithmetic to do what a plain loop says
directly, keep the loop. A loop is also fine on a [hot path](#hot-paths) where a
profile shows a stream's overhead.

## Single exit

A method or lambda has at most one `return`, as its last statement, and a void
one has none; Checkstyle's `ReturnCount` check enforces this.

- Guard clauses throw (`checkArgument`, `checkState`) rather than return.
- For a chain of conditions, assign a `final` local in an `if`/`else if`/`else`
  chain, or use a switch expression, and return it once. Where a choice between
  two values fits a single ternary, prefer the ternary to an `if`/`else`; never
  nest ternaries.
- Don't carry "done" out of a loop in a flag: write a search as a stream
  (`anyMatch`, `filter(...).findFirst()`), and a loop that stops on an event as
  recursion over a `switch`.
- In a `forEach` lambda, invert the condition rather than `return` to skip an
  element.
- A loop that runs a fixed, small number of times is written out as its steps.
- When a change alters what a method does, rewrite the method as the new
  sequence of steps rather than wrapping the old body.
- On a [hot path](#hot-paths), keep a loop with early returns where a stream
  would cost measurably, and mark the method
  `@SuppressWarnings("checkstyle:ReturnCount")`, so the exception is stated
  where it is made.

## Hot paths

Before restructuring code, ask how often it runs. Code that runs once per option
on each pick, once per cell, or once per vessel on each step is a hot path: the
buckets, market quotes, catch valuation, the legality check's predicate
combinators and a picker's visit of option values are examples, not the whole
set. Code that runs once per build or per run, such as a constructor or scenario
wiring, is not.

On a hot path, a style rule never justifies an extra pass over the data or an
extra allocation per element: keep the work to a single pass where it was one,
even if that keeps a mutable accumulator or an early return.
