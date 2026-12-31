# Factories and scenarios

This document holds the rules for writing factories and scenarios, reading
mutable state and input tables, tasks and events, model time precision, sharing
data across simulations, and determinism. How the framework runs factories and
scenarios (component ownership, levels and scopes, vessel components, vessel
creation and statements, registration, services, scheduling) is in
`../how-it-works/runtime-model.md`.

The model is built around a declarative configuration → runtime object pattern:

- `Factory<S extends Scope, P>` (`core/.../Factory.java`) is a source of a `P`
  that a scope resolves; it has no methods. Most simulation components (species,
  regulations, vessels, allocators, providers…) are expressed as a `Factory`
  implementation plus a plain value/config class, so that scenarios can be built
  either programmatically or deserialized from YAML.
- Scenario-building code composes static helpers only. A helper takes all its
  arguments and returns a finished scenario part, which is a factory. Scenario
  code calls nothing on a helper's result. Never call `.get(scope)`,
  `.apply(...)`, or `.test(...)` directly in scenario-building code; resolving
  the graph is the framework's job at simulation-start time, not something
  scenario code does itself.
- Extend one of the `ComponentFactory` level classes (`GlobalLevelFactory`,
  `SimulationLevelFactory`, `SchedulingFactory`, `AgentLevelFactory`,
  `DerivedLevelFactory`, or `ReporterFactory` for a reporter). In a build,
  obtain every `ComponentSource` input with `resolve(input, scope)`: call
  `get()` on the returned `Supplier` on use (required for a
  `ComponentSelector`), or `resolve(input, scope).get()` during the build for a
  factory (also how tests and code outside `core` resolve factories). See
  "Levels and scopes" in `../how-it-works/runtime-model.md`.
- **Each kind of thing is an agent's, the run's or nobody's, and every factory
  that builds that kind takes the matching level.** The kind is the type the
  factory's consumers ask for, such as `Gear`, and that type's Javadoc says
  whose it is ("A vessel's fishing gear"):
  - **an agent's**: an `AgentLevelFactory`, even when the product is stateless
    or identical across the fleet: two vessels with the same model of engine
    have two engines;
  - **the run's**: a `SimulationLevelFactory`, or a `SchedulingFactory` if its
    build schedules steps;
  - **nobody's**: a `DerivedLevelFactory`, which takes the level of its inputs,
    or a `GlobalLevelFactory` if it has no factory inputs.

  When the type's Javadoc does not say whose the kind is, ask in this order:
  1. If this agent left for good, as when a vessel leaves the fishery, would
     this go with it? Then it is the agent's: a vessel's gear, its memory, its
     way of sorting a catch.
  2. Would it start afresh in a new run? Then it is the run's: a market whose
     prices move, a social network, the records of what happened. A thing drawn
     at random that the run then leaves alone, such as a generated bathymetric
     grid, falls under 3: its random number generator is an input and gives it
     the run's level.
  3. Otherwise it is nobody's: a speed, a unit conversion, a price table, a
     bathymetric grid.

  Propose the answer to a person, and once they confirm it, write it in the
  type's Javadoc. When two factories of one kind seem to call for different
  answers, there are two kinds under one type: stop and ask.

  A general type, such as a number, a date or a list, is no kind of its own. Its
  factories take the level of their inputs.

  Whether sharing the product would do any harm is a different question, and its
  answer does not say whose the product is.

  Then check the answer. Each of these ties a product to an owner, so a product
  that seems to be nobody's and has one of them is either misunderstood or two
  things in one:
  - **the product holds mutable state** of its own (a memory, a network, an
    accumulator). A derived factory whose inputs are all global would be global
    too, and would share that state across simulations. A product that only
    holds a reference to a mutable object it was given isn't stateful on that
    account: the state belongs to whatever built that object. A cache is not
    state of a run: its values depend only on the factory's inputs, so a derived
    factory is right and gives the cache the level of its inputs
    (`ShortestRouteFinderFactory`). Everything the cached values depend on must
    then be an input of the factory, even one it never reads, so that a derived
    scenario gets a new cache, and the cache must be safe to use from several
    threads, since the simulations sharing it may run in parallel. A shared
    cache lives as long as its factory;
  - **`newInstance` uses the scope itself**: it registers its product (a
    listener, `scope.register`, a final process). A derived factory with global
    inputs would build it once, from the first scope it was given. Registration
    goes through the protected statics of the level class that fixes where it
    registers, so only `SimulationLevelFactory` and `AgentLevelFactory` can
    register a listener, and only `SimulationLevelFactory` a final process; see
    "Registration" in `../how-it-works/runtime-model.md`;
  - **`newInstance` has side effects**, such as changing the objects its inputs
    give it (`InitialPricesFactory` sets the prices of the markets it is given).
    The scope decides how many times the side effect runs, so it shouldn't
    depend on what the inputs happen to resolve at. Drawing from a random number
    generator passes this check: the generator is the run's, so each run draws
    once.

  Contextualising a reporter does not decide the level either. A product that is
  an agent's or the run's contextualises through its owner's level class: a gear
  binds its fishing duration to its vessel. The factory of a product that is
  nobody's cannot contextualise. When it has to ask a reporter, as an
  allocator's may, it is a `SimulationLevelFactory` instead of a derived one.

  See `DerivedLevelFactory` for which properties count as inputs, and use
  `Scope` or `<S extends Scope>` for the build scope.

- `Scenario` is an immutable (Lombok `@Builder`) bag of named component
  `Factory` instances plus a starting date/time. A scenario that differs in some
  value is derived from it, leaving it untouched: `with(address, value)`
  replaces the value at an address that starts at a component's name
  (commons-beanutils syntax, e.g. `gear.proportion`), copying every factory
  above the replacement and keeping every other one, so global products stay
  shared; `withComponent(name, factory)` adds a component, and
  `withStartingDateTime(start)` moves the start. Calibration derives one
  scenario per candidate. A run is started with its seed and, optionally, its
  id: `startNewSimulation(seed[, simulationId])`.
- Share a component by reusing one factory variable (two things take two
  variables; see "Component ownership" in `../how-it-works/runtime-model.md`). A
  value that varies by a vessel attribute is a selector over factories, not a
  reporter (see "Vessel components" in `../how-it-works/runtime-model.md`).
- **Nothing goes on `Vessel` unless every possible model needs it.** State or
  queries that only some models need (a chosen destination, the current fishing
  trip, whether a fishing trip started today) live in components of their own,
  or in other objects built for the models that need them, never as fields or
  methods of the vessel. Nor does anything keep a vessel's history: a model that
  needs a past fact has a component that listens for it and keeps that alone, as
  `LastFishingTripStart` does.
- **A factory takes each simulation service it uses as an input**: the random
  number generator, the clock, the starting date-time, the event publisher or
  the run's id. Its helper passes the service's factory
  (`randomNumberGenerator()`, `clock()`, `startingDateTime()`,
  `eventPublisher()`, `runId()`), so scenario code never names it. The portrayal
  factories in `gui` have no helpers, so the GUI class passes the service. A
  product that needs the present holds the `Clock` and asks `clock.now()`
  whenever it acts. Scenario code composes the present as a reporter with
  `now()`. Two kinds of factory take no such input: a scheduling factory reads
  the date and the start off the schedule its scope offers, and
  `SteppableRandomSequenceFactory` takes no generator, because MASON's
  `RandomSequence` draws from the simulation's own.
- What runs when is said in the scenario, by wrapping a steppable in one of
  core's scheduling wrappers (`scheduledOnce`, `scheduledRepeating`,
  `scheduledByDateTime` and the rest); see "Scheduling" in
  `../how-it-works/runtime-model.md`. Never rely on scheduler ordering for
  correctness. This does not mean that results are the same in any processing
  order: they may differ, and each order must be valid.
- Scenarios are serialized to/from YAML via SnakeYAML (`io/.../ScenarioLoader`,
  `ScenarioWriter`); `ScenarioLoader` restricts deserializable classes to
  configured prefixes (`uk.ac.ox.poseidon`, `java`, plus caller-supplied extras)
  as a safety measure — keep this in mind if adding factories in new packages
  that scenarios need to reference.
- **Every `Scenario` must remain serializable to YAML.** Anything hung off a
  `Scenario` (components, factories, nested config) has to survive a SnakeYAML
  round-trip — don't introduce fields/types that can't be represented that way.
- **Never edit scenario YAML files** (by hand or script, even for an identical
  diff): change the Java (including renames), rerun the writer
  (`writePeterSnapperScenario`), and commit its output as-is with the Java
  change (no YAML review; include any prior drift).
- **When building a `Scenario`, use the static helper methods of each package's
  `Factories` class, never a factory's builder.**
- **In scenario-building code, write a factory inline where it is used, and give
  it a local variable only when:**
  - **it is used more than once.** This is about identity, not tidiness:
    products are stored by factory identity, so two inline copies of the same
    expression build two different objects. When an object must be shared (e.g.
    one per-vessel memory that both a learner and the view read), a single named
    instance is what makes it shared, and inlining it would silently duplicate
    it;
  - **it is a root-level component** of the `Scenario`
    (`.component("name", ...)`);
  - **something outside the scenario needs to reach it**, such as the GUI or a
    calibration (by component name or property path).
  - **a local name makes the surrounding code easier to read**, for example by
    naming a long or deeply nested expression in a behaviour tree.

When adding a new simulation component (a new kind of provider, allocator,
regulation, etc.), follow the existing pattern in the relevant package: a plain
class implementing the domain interface, plus a `*Factory` that YAML scenarios
instantiate, and a static helper method added to that package's `Factories`
class for programmatic construction.

## Factory class shape

`*Factory` classes are immutable: their fields are final and they have no
setters. Each has a Lombok builder and at most one constructor apart from the
builder's.

- A package-private constructor that takes all the fields, called by a helper in
  the factory's own `Factories` class. A helper that only composes other helpers
  can live in another package. The portrayal factories in `gui` have public
  constructors for now because they have no helpers.
- `@SuperBuilder(toBuilder = true)`: `ScenarioLoader` builds factories through
  it, and `toBuilder()` makes a changed copy.

Don't add a public static method that builds the factory either. A helper that
takes something else, such as a string to parse, converts it and calls the
constructor.

Validate in the constructor, including that hand-written builder constructor:
the builder calls it, so construction and YAML loading reject the same inputs.
More generally, every check lives in the part that has the value or input, and
fails as early as that part can: through the type system first, else when the
part is built or resolves its input, else when it uses it, with a message naming
the cause.

A scenario has one kind of part: a factory or a literal (a scalar, an enum, a
list or a map). Every builder property of a factory is a factory, a literal, or
a list or map of these, recursively; `FactoryPropertiesTest` checks it.

A factory resolves dependencies and constructs its product. Named runtime
calculations and extractors have concrete product classes, including when they
implement `Function` or another functional interface. Their behaviour and
behavioural documentation belong on the product; the factory carries the
construction and its pointer documentation. This applies to one-line extractors
too. Returned lambdas and method references are appropriate for forwarding to
behaviour already defined elsewhere, or for explicitly agreed plain-function
products.

Prefer composing or parameterising existing factories (in the package or `core`,
e.g. constant/random/temporal providers) over writing a bespoke `Factory`.

Compose at the level of the parts a scenario wires: each piece of a composition
should mean something on its own to a reader of scenario code, and be used, or
plausibly usable, in more than one composition. Don't split a part into internal
pieces that only one class uses, or that only forward; keep such a piece inside
the part, as a field or a private method.

Use these usual letters for type parameters. A type may reuse a letter where its
declaration makes the meaning clear.

- `S` for a scope
- `P` for a factory's product
- `C` for a reporter's context
- `T` for a reporter's input, or the main type a class is about
- `R` for a result
- `A` for an agent
- `D` for a destination
- `O` for an option

Not every field on a factory needs to be `Factory`-typed. Wrap a field in
`Factory<? super S, ? extends X>` only when its value must be _resolved against
the scope_ — a nested component (`ModelGrid`, a species list), something
computed at build time, or a value that legitimately varies per scope. A plain
literal that's just configuration — a `String`, `double`, `int`, `boolean`, an
enum — stays a plain field, exactly like `separator` on
`TimeIndexedBiomassGridsFromNetCdfFactory`. Wrapping a literal in
`Factory<Scope, String>` "for consistency" or "to be safe" is over-engineering:
it adds a layer of indirection nothing resolves differently through, and every
call site has to write `object("value")` for no gain.

Type each input that a build resolves, and each reporter lookup, on the scope of
its level class:

| Level class                 | Inputs are typed on                                                           |
| --------------------------- | ----------------------------------------------------------------------------- |
| `GlobalLevelFactory<P>`     | none: it takes no factory inputs                                              |
| `SimulationLevelFactory<P>` | `? super SimulationScope`                                                     |
| `SchedulingFactory<P>`      | `? super SimulationScope`                                                     |
| `AgentLevelFactory<A, C>`   | `? super AgentScope<A>`, or `? super SimulationScope` for an input of the run |
| `DerivedLevelFactory<S, P>` | `? super S`                                                                   |
| `ReporterFactory<C, T, R>`  | `? super SimulationScope` for an input; `? super AgentScope<A>` for a lookup  |

A source that a build only hands on is typed on the scope it is later resolved
in, such as `VesselSpecificationFactory`'s behaviour and additional components,
typed `? super AgentScope<Vessel>`. A reporter input is a `ReporterFactory`,
typed by whom the reporter is asked about, not by a scope.

## Live parameters, with a plain-value overload

A building block reads its model parameters (a threshold, a duration, an amount
of time, a rate) each time it is used, rather than fixing them when it is built.
It then works the same whether the parameter is fixed, depends on the date, the
vessel or the state of the simulation, or is changed mid-run, and any reporter
in `core/providers` can feed it.

A live parameter is a _reporter_, a `Reporter<C, T, R>` built by a
`ReporterFactory<C, T, R>`, both in `core`. Asked for its context, with an input
when its question takes one, it computes and reports a result at that moment: a
constant, the current date-time, a property of the vessel, a comparison with a
threshold, a cell's value, a property of a route. A consumer takes it as
`ReporterFactory<? super C, ? super T, ? extends R>`, and one that supplies no
input accepts `? super Void` as the input type, so every reporter without input
fits it. Numbers are boxed: there are no primitive reporters.

A reporter has nothing of its own: it answers from its inputs and from the
context it is asked about, so one reporter answers for every vessel that has the
components it reads, whoever asks. Whatever it uses from a run (the clock, the
random number generator, a sequence of ids) is an input of its factory, which
the helper fills in. An input that is fixed when the reporter is built is shared
by all vessels; give what differs between vessels as a reporter. State that a
reporter created for itself would be shared by the vessels, and by the runs when
it has no input from a run, with no error: give that state a component of its
own and make it an input, as `prefixedId` does with its `IdSequence`. Its fields
are `final`, which `ReporterFieldsTest` checks.

The context and input types a reporter declares say what it reads:

- the type it reads, when it reads its context or input itself; one that looks
  up a component reads its context, and declares the agent that has the
  component;
- a type parameter, when it only passes its context or input on to something it
  holds, such as another reporter or a time window, or reads nothing of the
  agent but the component it looks up (`C extends Agent`);
- `Object`, when it neither reads it nor passes it on, so that it fits wherever
  any is given.

A reporter passes its input on, unchanged, to every reporter it holds, whether
or not it also reads it, so that reporters compose:
`dayOfWeekOf(dateTimeAfter(now(), travelTimeToCell(engine, routeFinder)))` is
the weekday of arrival at a cell because each reporter hands the cell to the
next. Decide for each held reporter separately. It gets something else in three
cases only:

- The input is tested against its answer: ask it with no input, as
  `lessThan(threshold)` does.
- It is asked about the input itself: the input becomes its context, and it gets
  no input, as in `other(reporter)`.
- It reads a value that the reporter holding it has worked out: that value is
  its input, as `condition(subject, predicate)` gives `predicate` the subject it
  has read.

When a held reporter seems to need a fourth case, stop and ask.

The context is the agent the code runs for (a vessel today), that agent's state
captured with an action or event (`HasAttributes`, which `Vessel`,
`FishingActionEvent` and `Sale` implement), or a void context (`Void`) for a
component with no agent. Everything else is input: a cell, a route, a
fishing-action event, a trip, a fuel station. Whatever reads a vessel (a reader
of its state such as `currentCell()` or `vesselProperty(...)`, a route, a cell
test, a time cost) is asked for it as its context, so one reporter serves every
vessel. A shared query gets its vessel only from the call; a component's
operation gets its agent through contextualising, never as an argument, so
option values, valuation and cost take no vessel; a task gets its vessel from
its behaviour tree during its agent's step. Attribute reporters
(`stringAttribute`, `doubleAttribute`) take `HasAttributes` as their context, so
a fleet segment or gear key reads the same on a vessel now and on its state as
recorded with an action or event; a reporter of live vessel state, such as
`currentCell()`, is refused at compile time where captured state is the context.
`now()` means the present everywhere, captured state included.

A picker is not a reporter but part of its vessel: a `Picker<O>`, whose `pick()`
takes no arguments and returns an `Optional<O>`. Every picker factory builds one
per agent. A position that chooses, such as the trip planner's initial
destination, takes a picker; where there is no choice to make, give it
`alwaysPick(currentCell())`. A nearby-cell picker takes an optional cell picker
for its search centre and falls back to the agent's position when none is given
or it picks nothing. A trip is told its destination, so it takes a reporter of a
plain one, such as `homePort()` or `plannedInitialDestination(tripPlanner)`.

A test relating the agent a call is for to another agent, such as a friendship
condition, takes that other agent as its input and runs reporters for it with
`other(...)`, which takes a reporter without input:
`condition(other(vesselProperty("homePort")), equal(vesselProperty("homePort")))`
holds when the other vessel's home port is the vessel's. A reporter without
`other(...)` runs for the agent the call is for.

A factory binds a reporter's context once during construction with
`contextualised(scope, reporter)`, a protected static of the level classes
allowed to contextualise: `SimulationLevelFactory` supplies a `Void` context and
`AgentLevelFactory` its agent. Any other factory calling it does not compile, so
a missed level declaration cannot widen a contextualising factory and share its
component across vessels. The result is a `Function` of the reporter's remaining
input. For a reporter with no input,
`toSupplier(contextualised(scope, reporter))` gives a `Supplier`. Adapt a
contextualised Boolean function to a `Predicate` with `function::apply` when the
product takes one. Contextualising removes only the context and keeps live
inputs live. A reporter input is typed `ReporterFactory`, so a selector over
reporters does not compile where a reporter is consumed: a reporter varies per
vessel through its context, by reading an attribute. Where vessels need
different components, select the consumer. A build that needs a sequence of ids
of its own holds an `IdSequence` rather than constructing a reporter.

A yes/no is a reporter with a `Boolean` result. A fixed result is `constant(x)`
wherever a reporter is expected: a filter (`constant(true)`), a per-input result
(`fixedRateDiscarding(species, constant(rate))`) or a reporter without input.
Each combinator (`condition`, `allOf`, `anyOf`, `not`, `combinedDuration`…) has
one signature, which takes reporters with or without input, so a helper
returning a reporter matches it without declaring anything more.

A block is one of two shapes, told apart by whether an argument stands for the
block's subject, the thing it works on.

A _test_ (a block with a yes/no result), a _row reader_ and a _collector_ work
on their subject directly, and whatever applies them hands the subject over, so
no argument stands for it and they take only what configures them:
`lessThan(threshold)`, `withinTimeWindow(timeWindow)`, `vesselIsDockedAt(port)`,
`stringFromRow("habitat")`, `toSet()`. `condition(subject, predicate)` gives a
test the result of a reporter, a regulation gives it the action it judges, a
filter each candidate, a test of the vessel reads the vessel the call is for,
`mapFromTable` and a collector apply a row reader to each row, and `collect`
applies a collector to its elements. Tests take this shape because they are
combined over one subject (`allOf`, `anyOf`, `not`) and handed to callers that
already hold it; collectors combine the same way within their own family
(`groupingBy`, `mapping`). [naming.md](naming.md) says how to name a test.

Every other block takes all its operands as arguments, the operand its
computation starts from first, so a call reads in the order data flows:
`condition(subject, lessThan(threshold))`, `mapLookup(key, map)`,
`dateTimeAfter(referenceDateTime, amount)`, `durationBetween(start, end)`,
`collect(elements, collector)`. A computation of one's own becomes a block that
takes its operands, so each call names what it computes.

The package's `Factories` class offers the live version plus an overload taking
a plain value that it wraps in `constant(...)`:

- `between(double, double)` and `between(ReporterFactory, ReporterFactory)` in
  `core/predicates/comparable`;
- `dateTimeAfter(referenceDateTime, DurationFactory)` and
  `dateTimeAfter(referenceDateTime, ReporterFactory)` in
  `core/providers/temporal`.

Use this shape for new building blocks even when no caller needs a varying value
yet: reading a `Constant` costs a call that the JIT inlines.

What counts as a plain value depends on the YAML:

- a `double`, `int`, `boolean`, `String` or enum is written to the YAML as it
  is, so the overload takes it directly;
- a `java.time` value, a `Quantity` or another object without a builder is not:
  the YAML would hold whatever its getters give, and loading it would fail. The
  overload takes its factory instead (`DurationFactory`, `PeriodFactory`,
  `TimeFactory`…), which is what scenario code holds anyway (`hours(3)`).

Never write the overload as a generic `foo(T value)` for such types:
`foo(hours(3))` would then compile with `T = DurationFactory` and wrap the
factory itself as the value. Nor should it take a plain
`Factory<? super S, ? extends X>`: a reporter factory is a factory too, so the
two overloads would differ only in how specific they are. A concrete factory
class such as `DurationFactory` is unambiguous.

This doesn't apply to the configuration literals of the previous section (a
column name, a separator, a file path): they say how to build or read something,
not how the model behaves, and stay plain fields.

A live parameter is validated where it is read, on every call: a component
cannot validate it when built, since it cannot tell whether the reporter it was
given is fixed. This is cheap for a comparison — `EpsilonGreedyPicker` checks
that a vessel's epsilon is in `[0, 1]` on every destination pick — but not for
work such as sorting the times of day or building a per-species array, where the
cost is real and worth weighing before going live. A bad value then fails on
first use rather than when the scenario is built.

## Read mutable state at the point of use

A component that reads a field off a mutable object (a vessel, a trip, market
state) resolves it inside the method that needs it (`receive(event)`), not at
construction or registration. A value that can legitimately be absent when the
component is built, or corrected later in the object's life
(`Vessel.getHomePort()` is empty until a later `HomePortUpdate` sets it), would
otherwise be cached too early, and the bug surfaces far from where the value was
captured. Failing loudly and early is no reason to resolve early.

## Tasks and events

A vessel keeps the same task objects until it exits, even while it follows
another behaviour. A task's fields therefore hold only the state of its current
run: set them in `start()`, or clear them when the run ends. A count or a date
that must last longer goes in a component of its own, which the task takes as an
input.

A task broadcasts on its vessel's event manager and adds no listener to it.
Nothing would remove the listener while the vessel lasts, and each run of the
task would add another. What listens to a vessel's events is a component, which
its `AgentLevelFactory` registers with `addListener`. A trip's own event manager
does take listeners during the trip, since they end with it.

An event reports what has happened, as values that are final when it is
broadcast, and is immutable: it copies any collection it is given. It may refer
to something that goes on changing, such as the vessel or the market, but a
reader that needs the state of one at that moment gets it as a value of the
event, like the vessel's attributes in a `Sale`. What is still under way stays
out of it: `TripEndEvent` gives the trip's destinations and profit, not the
`Trip`.

## Reading input tables

A scenario reads a CSV input with the `io` module's table helpers
(`uk.ac.ox.poseidon.io.tables.Factories`): `tableFromCsvFile` loads it. To turn
it into a value:

- `mapFromTable` makes a map with one entry per row, and `tableLookup` looks a
  key up in it, each built from a key reader (`multiStringKeyFromRow`) and a
  value reader (`doubleFromRow`, `stringFromRow`, `quantityFromRow` with its
  `massFromRow` and `speedFromRow`, `durationFromRow` with its `hoursFromRow`,
  or `moneyFromRow` in `fishing.money`). Every reader takes the column of the
  value before the unit or currency. A parameter read per vessel is a
  `tableLookup` keyed by a reporter of the vessel, such as one of its
  attributes;
- `collect(table, collector)` (`core.collectors`) applies a collector to the
  rows. Grouping rows by key is
  `collect(table, groupingBy(stringFromRow("key"), mapping(stringFromRow("value"), toSet())))`.
  The collectors are `groupingBy`, `mapping` and `toSet`, and mirror Java's
  `Collectors`; each gives an immutable result in arrival order.

A reader or collector reads values from the rows and keeps no row: tablesaw
hands out one `Row` object moved from row to row, so a kept row would be left on
the last one, with no error. Look here before writing a new reader: a value that
needs one is a new `…FromRow` helper beside these.

## Model time precision

Model date-times, times of day and durations have whole-second precision. When
converting a number to a temporal value, round to a whole second at the
conversion, in the direction the converter documents. Travel and pumping times
and drawn durations round up. `durationFromRow` rounds to the nearest second.

Reject temporal values passed between model components if they have a nonzero
nanosecond part. Validate fixed temporal arguments at construction and temporal
results of reporters on every read, since a reporter's result can become invalid
after construction. This rule applies to model time. MASON's internal scheduler
time remains an internal representation.

## Sharing data across simulations

A type meant to be read-only and shared globally (e.g. across every simulation
run from one loaded scenario) must not implement a mutable-by-contract interface
like `MutableGrid` — even if its own methods never mutate,
`MutableGrid.getField()` (or any analogous accessor) hands out a live mutable
handle to the backing structure, so the object is never actually immutable.
Follow the existing pattern instead: a small read-only sibling type that wraps
the mutable implementation without implementing its mutable interface (e.g.
`CarryingCapacityGrid` / `ImmutableBiomassGrid`, both
`extends DoubleGridWrapper` rather than implementing `BiomassGrid`).

Prefer Guava's immutable collection types (`ImmutableMap`, `ImmutableList`,
`ImmutableSet`, etc.) over mutable JDK collections (`HashMap`, `ArrayList`,
`HashSet`) for factory-produced results and other data that shouldn't change
after construction — this is already the convention for data shared across
simulations or handed out from a resolved `Factory` (e.g.
`FisheableBiomassGrids`'s use of `ImmutableMap`). Reach for mutable collections
only for genuinely local, mutable working state inside a method body.

## Determinism

A simulation's results depend only on its scenario and its seed: the same seed
gives the same results in one JVM or across JVMs, whatever ran before it. Code
that runs during a simulation therefore never iterates a collection whose order
depends on identity hash codes:

- a `HashMap` or `HashSet` keyed by a class without its own `equals`/`hashCode`
  (`Vessel`, `Market`, `Fleet`, most components) iterates in an order that
  changes from run to run, because identity hash codes depend on how many the
  thread has already handed out. Use a `LinkedHashMap` or `LinkedHashSet`
  (insertion order), a Guava immutable collection, or sort by a stable key. A
  hash collection that is only looked up, never iterated, is fine;
- Guava graphs: set `incidentEdgeOrder(ElementOrder.stable())`, since the
  default order of a node's neighbours is unordered (`SocialNetwork`);
- `java.util.stream.Collectors.toMap`, `toSet` and `groupingBy` build hash
  collections: use Guava's `toImmutableMap`/`toImmutableSet` or pass an ordered
  supplier when the result is iterated. The collectors in `core.collectors` keep
  a stated order.

Keys with value equality (`String`, `Species`, `Cell`, records, `@Value`
classes, enums) iterate in the same order in every run, so they keep runs
reproducible. Results should still not depend on that order: it follows the
keys' hash codes, which change whenever a key type or its fields do, and a
change that should leave results alone would then alter them. Where the order
matters, use the same remedies as above. Randomness comes only from the
simulation's random number generator. Each example scenario has a test that runs
the same seed twice in one JVM and compares the results
(`PeterSnapperScenarioTest.sameSeedGivesSameLandings`).
