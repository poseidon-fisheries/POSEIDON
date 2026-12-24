# Runtime model

How the framework turns a scenario into a running simulation. The rules for
writing factories and scenarios are in `architecture.md`.

## Component ownership

`ComponentFactory` builds once per owner and keeps the result in the owner's
`Components`, keyed by factory identity. The owner is the simulation, the agent
or the global factory according to the factory's level, and each holds one
`Components`; a global factory's own is locked, since simulations may reach it
at once. The same factory object given to several inputs shares its component at
that level: one hold per vessel, one market grid per simulation. A reporter is
never a vessel's: one serves every vessel of a run, or every run when none of
its inputs is a run's. A copy made by derivation builds its own, so two things
take two variables. A variable given to a factory means its owner's component,
or, in a reporter, that of the vessel the reporter is asked about (see "Vessel
components"). A `Components` keeps one stack of the teardowns registered by its
owner's builds and runs it in reverse order when its owner ends; nothing is
dropped earlier, so teardowns are not tracked per component.

## Levels and scopes

A factory's **level** says which owner its product belongs to: global (`Scope`),
a simulation (`SimulationScope`) or an agent such as a vessel
(`AgentScope<Vessel>`). There is no level below the agent. A level class
declares it, and binds the two scope types a factory has: the scope that may
resolve it (S) and the scope its build receives (B), which `newInstance` takes.

| Level class                 | Resolvable from                | Build receives          | Component held                          |
| --------------------------- | ------------------------------ | ----------------------- | --------------------------------------- |
| `GlobalLevelFactory<C>`     | `Scope`                        | `Scope`                 | once, in the factory's own `Components` |
| `SimulationLevelFactory<C>` | `SimulationScope<?>`           | `SimulationScope<Void>` | once per simulation                     |
| `SchedulingFactory<C>`      | `SimulationScope<?>`           | `SchedulingScope`       | once per simulation                     |
| `AgentLevelFactory<A, C>`   | `AgentScope<? extends A>`      | `AgentScope<A>`         | once per agent                          |
| `ContextLevelFactory<X, C>` | `SimulationScope<? extends X>` | `SimulationScope<X>`    | once per context of the asking scope    |
| `DerivedLevelFactory<S, C>` | `S`                            | `S`                     | at the narrowest of its inputs' levels  |
| `ReporterFactory<C, T, R>`  | `Scope`                        | `Scope`                 | once per simulation, or as global       |

In the last row, `C` is the type of the context the reporter is asked about, not
of the component, which is a `Reporter<C, T, R>`.

`SimulationScope<X>` takes the context type of the components built in it: the
simulation's own scope, and `SchedulingScope`, have `Void`, and an
`AgentScope<A>` has its agent. Both take that type in argument positions alone,
which is why a generic factory's build can receive a vessel's
`AgentScope<Vessel>` as an `AgentScope<A>`; their Javadoc states the rule.

Every factory answers `levelFor(scope)`: a level class returns its constant
level, a `ContextLevelFactory` the asking scope's, and a `DerivedLevelFactory`
the narrowest of its inputs'. A `ComponentSelector` is not a factory and has no
level of its own; where core needs one, it counts as agent level, since its
selection reads each agent's attributes, so a derived factory over a selector is
held per vessel while each entry is held at its own level. A factory holding a
contextualising input, at any depth, is built in the scope it is asked in.

`ReporterFactory` is the derived factory that every reporter's factory extends.
Its build receives a plain `Scope`, never a vessel's, so a reporter cannot keep
one vessel's component. Its own `resolve` takes only an input that is every
run's or one run's, and refuses any other when the reporter is built. A property
typed on an `AgentScope` is not an input: the reporter looks it up on the agent
it is asked about (see "Vessel components"), so it does not count towards the
level: `travelTimeToCell(engine, pathLengthCalculator)` has the level of its
path-length calculator, though each vessel has its own engine.

Components are obtained through `resolve`; `ComponentFactory.get(scope)` is
package-private and called only by `Components` and core's scope code.
`resolve(input, scope)` finds or builds the component for the scope's owner at
the input's level and returns it as a `Supplier`: constant for a factory,
reading the current selection for a selector. The compiler checks the input's
scope type against the scope's; `resolve` checks the level again at run time,
since derived levels are known only then, and rejects a source that is neither a
`ComponentFactory` nor a `ComponentSelector`. A scope wider than the factory's
level is refused, and a narrower one is widened by constructing a scope of
exactly that level over the same owners, so a build receives nothing a narrower
scope offers, and its registrations go to the `Components` that hold its
product. The value of a factory's component needed during a build is
`resolve(input, scope).get()`. A selector's `get()` while a build is running on
the calling thread throws, naming the reader and the selector: read on use
instead, so that a component follows the selection. The check is per thread,
since calibration runs simulations in parallel.

## Simulations

`Scenario.startNewSimulation(...)` builds a `Simulation` by resolving every
component factory against a fresh `SimulationScope`. `Simulation` extends
MASON's `SimState` and owns the `TemporalSchedule`, an `EventManager`, and the
list of resolved components; `finalProcesses` run at `finish()`.

## Vessel components

Whatever is built for a vessel (its gear, engine, fuel tank, hold, catch
sorting, behaviour, tasks, memory, pickers, option values, learners, recorders,
listener wrappers) is a component of its `AgentLevelFactory`, held in the
vessel's `Components` from its creation, first resolution or first selection
until the vessel exits, whether or not a selector currently selects it. There is
no component of a different kind and no name for one: a consumer is given the
factory, as an input, and obtains it in its own build with
`resolve(factory, scope)`. For example, `fishing(gear, hold, fuelTank, ...)` and
`refuel(fuelTank, ...)` take factories.

A reporter that reads a vessel's component looks it up on the vessel it is asked
about, with `componentFromContext(source)`, each time it is asked:
`componentProperty(hold, "availableCapacityInKg")` reads that vessel's hold, and
`expectedFishingEventDuration(gear)`, over a selector, reads that vessel's
current selection. The lookup never builds, so asking gives a vessel nothing. A
source whose component is not a vessel's own (shared by a run or by every run,
or at a level that depends on who asks) is refused when the reporter is built. A
vessel without the component stops the run, with an error naming the vessel and
the source.

> Every vessel a reporter is asked about must have the components the reporter
> reads. A vessel absent since its creation, or one that has never selected the
> behaviour that uses a component, has not built it: list the component among
> the specification's additional components, or ask only vessels that have it.

For example, only `hasStartedFishingTripToday(lastFishingTripStart)` reads a
vessel's `lastFishingTripStart()`, so nothing builds it unless the specification
lists it.

A component's history starts when it is built: at the vessel's creation for what
the vessel is made of from the start (its additional components and its starting
behaviour's components), and at an entry's first selection for what only that
entry uses. A listening component knows what has happened since then.

A **selector**
(`selectedBy("main_fishing_gear", entry("PS", purseSeine), entry("OTB", bottomTrawl))`)
is a `ComponentSelector`, a `ComponentSource` that is not a factory and builds
nothing. It reads one attribute of the vessel and selects the entry for its
value. An entry may itself be a selector; a selector matches a vessel when the
chain of entries it follows reaches a factory, and `hasEntryFor(attributes)`
answers without building. The vessel's `Components` holds, under the selector, a
reference to the selected entry's component, which is held at the entry's own
level; each selector walks the chain itself, so the order selectors are
re-selected in does not matter. A value it does not list leaves no selection:
for the behaviour, the vessel is then absent, so the behaviour's listing states
which values the model covers; for any other selector, `get()` on its supplier
throws, naming the vessel, the selector, the attribute that no entry matched (a
nested selector's own, if the chain stops there) and its value. Resolving a
selector builds the entry its vessel's current attributes match, so its errors
surface when the vessel is built. The supplier `resolve` returns for a selector
reads the current selection on each `get()` and never builds.

A selection never changes during a run, since attribute updates apply only while
the behaviour is not running. After an update, the vessel's `Components`
re-select every selector, and build any entry selected for the first time there
and then. Nothing is built again, dropped or torn down by a change of selection,
and returning to an entry gives back the instance built earlier with its state:
a vessel switching from trawl to seine and back fishes with the same trawl gear,
and every entry resolves the same hold. Listeners that an entry registered keep
receiving events while another is selected, so a scenario that wants an entry to
read only the observations made with its gear shares one memory partitioned by
gear, as NW Med does. A value listed twice fails when the selector is
constructed. Only agents have attributes, so a selector given to a
simulation-level factory does not compile. Deriving a scenario with
`Scenario.with`, and the checks that walk it, go through selectors into their
entries.

## Vessel creation

The **vessel specification**
(`vesselSpecification(fleet, behaviour, additionalComponents...)`: the behaviour
is its root task factory or a selector over root tasks, and the additional
components are a list of factories or selectors, resolved in the order given) is
what a vessel of the scenario is made of, and the only thing that creates
vessels. A creation source (`createVesselsAtPort`, the vessel register) supplies
an id, an `Optional<String>` home-port code and attribute values for each
vessel. Each source states the home port itself, and a vessel's label is its id.
The vessel resolves the code against its port grid once, when it is given, and
keeps a non-null `Optional<Port>` and `Optional<Cell>`, present only for a
modelled port; no code, or a code naming no port, leaves them empty and the
vessel absent. A creation source supplies the code and never a `Port`, so the
port grid is the only route to a home port. `createVesselsAtPort` rejects, when
it is built, a port its vessels' port grid does not hold (that very port, not
one with the same code), then supplies the port's code. The `homePort()`
reporter gives a plain `Port` and fails, naming the vessel, if there is none, as
do `HomePortCatchValuation` and `TravelTimeHomeFromCell`: they run inside a
present vessel's behaviour.

Creation runs in a fixed order: the vessel joins the fleet with an account,
takes its home port and attributes (which place it at its home port if it is
present; see "Whereabouts"), and builds its components, present or absent, the
behaviour first if its attributes select one, then the additional components as
listed, whatever its presence; everything else a vessel has is built because a
build resolves it; only then is its first step scheduled, at the current
instant. The fleet announces no entry.

## Statements, selection and exits

A source states things about an existing vessel through the fleet: an
`AttributeUpdate` (values for the attributes it names; a missing value removes
one; unnamed attributes are untouched), a `HomePortUpdate` (an optional code; an
empty one clears the home port, and no statement leaves it unchanged), or its
exit. The two updates are separate, so a source can state either alone;
statements and fleet submission are package-private. A statement joins the
vessel's queue and takes effect at the start of the vessel's next step in which
its behaviour is not running, never inside the call that made it; one queued on
a vessel with no step pending schedules one at once. Scheduling wrappers, and so
statements and creations, run at ordering 0, and vessel steps at ordering 1:
every statement due at an instant is queued before any vessel steps then, and a
vessel takes its first step at the instant it is created. A vessel's account
changes at once, from any call.

When the queue changes the vessel's attributes, a present or absent vessel
selects the factories for the new attributes. A newly selected factory builds if
this is its first resolution for the owner. Returning to an earlier selection
preserves its instance and state. The vessel renews its behaviour tree when it
selects a different root task. Its account stays.

Becoming absent stops the behaviour stepping. Components and listener
registrations last until exit. The fishing event sharer delivers shared
observations only to present recipients. At exit, the vessel checks that it is
away from sea and ends its components, with teardowns in reverse registration
order. A hold with catch refuses the exit. The vessel leaves the field and
becomes absent, broadcasting `BecameAbsentEvent` if it was docked when the queue
started. Then it leaves the fleet, which announces the exit to its exit
listeners (`addExitListener`) and records the exit date against the id so later
statements fail and the id cannot be reused.

## Whereabouts

A vessel's `Whereabouts` are exactly one of `Absent`, `Docked` (holding the port
and when the stay there began) or `AtSea`; the vessel field agrees, and an
absent vessel is off it. Absent is neither docked nor at sea: it has no
position, so `getCell`, `getPoint` and `getCoordinate` fail on it,
`setCurrentCell` requires at sea, and `isPresent()` is the one check: true
unless absent. A present vessel always has its behaviour, which it checks before
stepping it. Every transition is checked against the current whereabouts: undock
(docked to at sea, `UndockingEvent`), dock (at sea to docked, `DockingEvent`),
docked to absent (`BecameAbsentEvent`) and absent to docked
(`BecamePresentEvent`). At sea to absent is an error, and absent to at sea has
no path. `isDocked()`, `isDockedAt(port)` and `getPortDockedAt()` read the
whereabouts; the last fails unless docked.

A vessel is present when its home-port code names a port in the port grid and
its behaviour component has a factory for its attributes (asked without building
it), and absent otherwise: modelled elsewhere, if at all. So a scenario states
which attribute values it covers once, in its behaviour's listing, with "no
component" for the rest. A vessel is created absent, and placed docked at its
home port, silently, if it is present. Becoming absent and becoming present
follow from the statements: a vessel whose code matches no port, whose home port
is cleared, or whose behaviour no longer resolves becomes absent; one that
resolves again becomes present, docked at its home port. A move between modelled
home ports leaves the vessel where it is and announces nothing: whether and when
it travels to its new home port is up to the scenario's behaviour. The vessel
compares its whereabouts before and after its whole queue, announces at most one
net change after component selection, and checks the at-sea error on the net
result. Both events carry the vessel, the date and the port, go on the vessel's
own event manager (which forwards to the fleet's), and are distinct from docking
events, so trip and effort listeners never read them as departures or arrivals.
The date is the step's, which `StepScheduler` passes to the vessel; the vessel
holds no clock.

A stay at port starts when the vessel docks, at the docking's date, when it
becomes present, at the step's date, or, for a vessel placed docked at creation,
at the date-time it is created, which `VesselSpecification` reads from the
clock: creation gives no earlier arrival. `Docked` holds that start, so
`CurrentPortStayStartDateTime` reads it from the whereabouts and holds nothing,
and the answer does not depend on when the reader was built.

A vessel's whereabouts at creation are its starting state: creation announces
nothing. The events give every change after that, including the exit of a docked
vessel, whose `BecameAbsentEvent` reaches fleet-level listeners before the
fleet's exit announcement.

The vessel register
(`scheduledByDateTime(vesselRegister(table, vesselSpecification, vesselIdColumn, eventCodeColumn, eventDateColumn, homePortCodeColumn, attributeColumns, creationCodes, changeCodes, exitCodes))`)
turns each row into dated statements. Its format is those eight literal fields:
the vessel id, event code, event date and home-port code columns, the attribute
columns, and the creation, change and exit codes. Building it rejects an empty
creation list and a code in two lists; a named column missing from the table, or
a row whose code is in no list, is rejected at simulation start. The register
reads the home-port code from its column and states it as the home port; only
listed columns become attributes, so the home-port column is one only if listed.
Creation supplies the row's attributes and code. Each later change row is
compared with that vessel's previous register row, not with the vessel's live
state: changed attributes yield an `AttributeUpdate`, a changed code a
`HomePortUpdate`, unchanged parts nothing, and becoming missing is a change. So
a row changing only the length cannot undo a home port another source set. The
register folds each vessel's rows dated at or before the start into one creation
at the start, home port included, and a vessel that exited by then is never
created, its exit recorded with the fleet. A code matching no port in the grid,
or a missing one, leaves the vessel absent.

## Registration

A build registers through its scope, never directly. In an agent's scope,
`register(registry, item)` registers in an `AgentRegistry` (the fishing event
sharer), which takes the agent from the scope and returns its own teardown; the
scope gives each teardown to its `Components`. Listeners and final processes
register only through the protected statics of the level class whose build scope
fixes where they register; the scopes' own methods are package-private. An
`AgentLevelFactory` has `addListener`, on its agent's event manager, and
`addSimulationListener`, on the simulation's, each with the teardown in the
agent's `Components`. A `SimulationLevelFactory` has `addListener`, on the
simulation's event manager with no teardown, since the simulation's `Components`
end only at the finish, which takes nothing back, and `addFinalProcess`, run
once at the finish. No other factory, a `ContextLevelFactory` or
`DerivedLevelFactory` included, can register a listener. The global scope offers
no way to register.

## Simulation services

The simulation's services are inputs: its random number generator (`rng()`), its
clock (`clock()`, `now()`, `startingDateTime()`), its event publisher
(`eventPublisher()`, the simulation's event manager as something to broadcast on
only) and the run's id (`runId()`). A scope does not offer the simulation to a
build: `SimulationScope`'s accessor is package-private, and the only readers,
all in `core`, are the services' own factories, the routing to the owner's
`Components` (`SimulationScope.getFactoryComponents`), the scope's registration
methods, `AgentLevelFactory`'s registration of an agent's listener on the
simulation's event manager, and the `SchedulingScope`. A service is
simulation-level, so a derived factory that takes one is at least
simulation-level.

## Scheduling

Scheduling is not something a scope offers. Only scheduling factories schedule:
core's scheduling wrappers (`scheduledOnce`, `scheduledRepeating`,
`scheduledByDateTime` and the rest, in `core/.../schedule/Factories.java`) and
the fleet factories. They extend `SchedulingFactory`, whose build receives a
`SchedulingScope` offering the simulation's schedule. A
`SimulationLevelFactory`'s build always receives a plain `SimulationScope`, and
a wrapper's input is typed `Factory<? super SimulationScope, ...>`, which no
factory typed in `SchedulingScope` is, so the steppable a wrapper schedules
cannot schedule anything itself.
