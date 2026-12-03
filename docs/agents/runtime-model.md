# Runtime model

How the framework turns a scenario into a running simulation. The rules for
writing factories and scenarios are in `architecture.md`.

## Component ownership

`ComponentFactory` builds once per owner and keeps the result in a `Components`
keyed by factory identity. The owner is the simulation, the agent or the global
factory according to the factory's level. The same factory object given to
several inputs shares its component at that level. A copy made by derivation
builds its own. Each owner has one stack of teardowns, run in reverse
registration order when its components end.

## Levels and scopes

A factory's **level** says which owner its product belongs to: global (`Scope`),
a simulation (`SimulationScope`) or an agent such as a vessel
(`AgentScope<Vessel>`). A level base class declares it (`GlobalLevelFactory`,
`SimulationLevelFactory`, `AgentLevelFactory`); a `DerivedLevelFactory` derives
it. `get` refuses a scope wider than the factory's level, and widens a narrower
one by constructing a scope of exactly that level over the same owners, so a
build receives nothing a narrower scope offers, and its registrations go to the
store that holds its product.

## Simulations

`Scenario.startNewSimulation(...)` builds a `Simulation` by resolving every
component factory against a fresh `SimulationScope`. `Simulation` extends
MASON's `SimState` and owns the `TemporalSchedule`, an `EventManager`, and the
list of resolved components; `finalProcesses` run at `finish()`.

## Vessel components

A **vessel component** (its gear, engine, fuel tank, hold, behaviour, option
values, learners, recorders) is made once, with `vesselComponent(factory)`, or
varying by one vessel attribute, and the component is what consumers take:
`fishing(gear, hold, fuelTank, ...)`, `refuel(fuelTank, ...)`,
`componentProperty(hold, "availableCapacityInKg")`. A consumer reads what the
component built for the vessel when it uses it, with `gear.of(vessel)` (or
`findIn` where absence is normal). A component is also a reporter of a vessel (a
global `ReporterFactory` whose product reads the vessel's component), so it goes
wherever a reporter of a vessel is expected: a picker takes the option values'
component as the option values of the vessel it picks for.

The vessel resolves the factories of its listed components in its
`AgentScope<Vessel>`. The vessel's selection gives the instance that direct
resolution of that same factory gives. Tasks, holds, fuel tanks and listener
wrappers that need their own instance per vessel use `AgentLevelFactory`.

A varying component
(`varyingBy("main_fishing_gear", entry("PS", purseSeine), entry("OTB", bottomTrawl))`)
maps values of one required vessel attribute directly to the factory that builds
the component for each. A value it does not list gives no factory: for the
behaviour, the vessel is then absent, so the behaviour's listing states which
values the model covers; any other component gives an absent vessel nothing, and
fails to build for a present one, naming the vessel, the attribute and the
value, including when an absent vessel becomes present. A present vessel thus
has every component its specification lists. Duplicate keys and mixed key types
fail when the component is constructed. Missing attributes and values of another
type fail when the vessel is given the component. With no listed values, there
is no key type to check, but the attribute is still required. A varying
component reads an attribute only, never another component, and a component
property drawn by `frozen` is drawn on the sampling factory's first resolution
for the vessel.

Only the vessel builds what a component's factories build: building the
component itself builds only its reader. Before a simulation starts, the
description's `ScenarioCheck`s run over every node: a component some consumer
uses but no vessel specification lists fails then, naming the consumer.

## Vessel creation

The **vessel specification**
(`vesselSpecification(fleet, behaviour, entry(...))`, one call whose trailing
named components keep the order they are built in) is what a vessel of the
scenario is made of, and the only thing that creates vessels: a creation source
(`createVesselsAtPort`, the vessel register) asks it to create each vessel from
an id, an `Optional<String>` home-port code and attributes. The specification
holds no attribute names: each source states the home port itself, and a
vessel's label is its id. The vessel resolves the code against its port grid
once, when it is given, and keeps a non-null `Optional<Port>` and
`Optional<Cell>`, present only for a modelled port; no code, or a code naming no
port, leaves them empty and the vessel absent. A creation source supplies the
code and never a `Port`, so the port grid is the only route to a home port.
`createVesselsAtPort` rejects, when it is built, a port its vessels' port grid
does not hold (that very port, not one with the same code), then supplies the
port's code. The `homePort()` reporter gives a plain `Port` and fails, naming
the vessel, if there is none, as do `HomePortCatchValuation` and
`TravelTimeHomeFromCell`: they run inside a present vessel's behaviour.

Creation runs in a fixed order: the vessel joins the fleet with an account,
takes its home port and attributes (which place it at its home port if it is
present; see "Whereabouts"), and builds its components, present or absent, the
behaviour first if its attributes select one, then the others as listed; only
then is its first step scheduled, at the current instant. The fleet announces no
entry.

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
holds no clock. Both `DockingEvent` and `BecamePresentEvent` are a
`PortStayStartEvent`.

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
scope gives each teardown to its store. Listeners and final processes register
only through the protected statics of the level class whose build scope fixes
where they register; the scopes' own methods are package-private. An
`AgentLevelFactory` has `addListener`, on its agent's event manager, and
`addSimulationListener`, on the simulation's, each with the teardown in the
agent's store. A `SimulationLevelFactory` has `addListener`, on the simulation's
event manager with no teardown, since the simulation's store ends only at the
finish, which takes nothing back, and `addFinalProcess`, run once at the finish.
No other factory, a `ContextLevelFactory` or `DerivedLevelFactory` included, can
register a listener. The global scope offers no way to register.

## Simulation services

The simulation's services are inputs: its random number generator (`rng()`), its
clock (`clock()`, `now()`, `startingDateTime()`), its event publisher
(`eventPublisher()`, the simulation's event manager as something to broadcast on
only) and the run's id (`runId()`). A scope does not offer the simulation to a
build: `SimulationScope`'s accessor is package-private, and the only readers,
all in `core`, are the services' own factories, the store routing
(`SimulationLevelFactory`, `PerSimulationFactory`), the scope's registration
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
