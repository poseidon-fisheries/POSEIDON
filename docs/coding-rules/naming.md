# Naming

Names are one of the strongest signals of whether a design is good: a name that
is hard to find, or that fits two things, usually means the parts are cut
wrongly.

## Read as English

Names read like proper English: code reads as sentences. Put verbs first for
tasks and actions (`startPurseSeinerTrip`, not `purseSeinerStartTrip`;
`chooseNextPurseSeinerDestination`), and keep noun phrases grammatical for
things (`purseSeineDiscardRatioBySpecies`). Tests read as statements whose
subject is the thing tested, never what it is tested against: left unsaid
(`lessThan(threshold)`, `withinTimeWindow(timeWindow)`) or named
(`dateTimeIsBefore(referenceDateTime)`, `vesselIsDockedAt(port)`,
`cellWasFishedThisTrip()`). Read the call with the thing tested in front: "a
date-time is within the time window", "the vessel is docked at the port"; the
sentence must be true exactly when the test is. Then check that the call site
reads naturally, for example `not(cellWasFishedThisTrip())`.
[factories-and-scenarios.md](factories-and-scenarios.md) says why tests are
built without their subject.

A parameter or field that takes a test is a request: a noun naming what the
component asks for (`predicate` in `not(predicate)`,
`optionEligibilityCriterion` in `greedyPicker`). What answers it, a helper, a
class or a scenario variable holding a test, is the test itself and reads as its
statement (`vesselIsDockedAt(port)`, `hasStartedFishingTripToday`), so the call
reads as a request answered: `not(hasStartedFishingTripToday)`.

Three combinators are exceptions to the rule that tests read as statements, and
keep their prefix names. `condition(subject, predicate)` takes a subject, a noun
phrase, and a predicate, a verb or adjective phrase, and English has no prefix
word that turns the pair into a statement. `actionCellPredicate` and
`actionCoordinatePredicate` lift a predicate onto an action's start or end, and
no single verb reads cleanly before every shape the inner predicate takes
(`in(...)`, `condition(...)`, a full statement).

## Spelling

Spell POSEIDON's own identifiers, comments and docs in British English
(`CatchCategoriser`, `minimise`). Names from stock libraries keep their own
spelling (Jenetics' `minimizing()`).

## Name the thing, not an adjective

Name the thing itself, as a noun or a noun with its qualifier (`keyedMemory`,
`memory`, `sharedEvent`, `keptCatch`), even for a short-lived local variable or
a lambda parameter. An adjective or participle on its own (`keyed`, `shared`,
`filtered`, `current`, `kept`, `remaining`) leaves the thing unnamed. A helper's
name reads with its argument, which names the thing: `other(homePort())` is the
other vessel's home port. Judge related names together and preserve their
balance when renaming one. Checkstyle catches known cases in
`config/checkstyle/checkstyle.xml`; the prose rule applies to every name,
including those outside that list.

## Name the quantity, not the mechanism

Name a parameter, field or variable for the quantity it holds, not for the
mechanism that uses it. Add words only where the referent is unclear without
them.

## Units

A quantity held as a bare number names its unit (`freeCapacityInKg`,
`getTotalBiomassInKg`). A method that returns a bare number names the unit; one
that takes it leaves the unit to the parameter's name. When the unit is known
only at run time, such as a currency, the name gives whatever part is fixed
(`amountPerKg`), and the unit sits beside the number (`amount` with
`currencyCode`) or the Javadoc says where it comes from. A quantity whose type
carries the unit (`Quantity<Mass>`, `Biomass`, `Duration`) takes a plain name
(`capacity`).

## Reporter arguments

The second `apply` parameter of a reporter names its input. When its declared
type is a concrete domain type, name it after that type (`dateTime`, `date`,
`cell`, `vessel`). When the type is a type variable or `Object`, name it
`argument`.

The first `apply` parameter names its context. When its declared type is a type
variable or `Object`, name it `context`; otherwise name it after its domain type
(`vessel`).

## Naming audit and Checkstyle upkeep

Before finishing an implementation or review, inventory every new or renamed
identifier and check each against all the naming rules. Include lambda
parameters, pattern variables and test helpers. A naming audit is complete only
when every identifier in that inventory has been checked. Skip manual checks
only for the exact cases tooling enforces, rather than the wider rule.

Rename an identifier with the LSP rename tool, or by searching its whole file,
so every use moves with it.

For each naming violation found while writing or reviewing code, check whether
Checkstyle catches it. If a missed case is a reusable naming failure likely to
recur, search its identifier uses across the codebase and assess false
positives. Add an exact-name restriction where it fits, rename affected
identifiers in the same change, and run the relevant Checkstyle checks. Scope
the restriction to the kinds of identifier where the word is unsuitable: a word
used as a verb can still fit a method name. Keep unusual or contextual cases in
the manual audit; explain when a proposed ban would reject valid names. Use the
published Checkstyle checks and their options.

## Cell, location and "field"

Name anything that is a grid cell (`Int2D`) with "cell" (`currentCell`,
`fishingCell`). Keep "location" for the general notion that could be a
continuous coordinate or a cell. Third-party APIs keep their own names (MASON's
`setObjectLocation`).

"Field" in a name is for MASON's field classes and for quantities with a value
at every point of the map, such as bathymetry. Name anything else for what it
holds: `Positions` (`vesselPositions`) for where each vessel is.

## Fields

Name a field after its full domain type in lower camel case (`OptionValues` →
`optionValues`, `CatchCategoriser` → `catchCategoriser`), with a role qualifier
when two fields of a class have the same type. A random number generator is
`rng` everywhere: fields, parameters, local variables and factory helpers.

## Reporter and function names

These rules cover every name that holds a reporter or function: fields,
parameters, factory fields, helper parameters and scenario variables.

- Name a read of a current value for the value it reads, such as `hourlyCost`.
  When an explicit input determines the answer, name the relationship, such as
  `rateBySpecies`.
- A named input claims the result depends on it: derive the value from its
  definition and name only the inputs it truly depends on. A name gathering
  qualifiers signals a wrong decomposition: find the intermediate value that
  holds some of them fixed, and name that.
- Make a fresh draw or selection visible in the name wherever it is used. Use
  `Sampler` for a draw from a distribution and `Picker` for selection among
  options. Use `Generator` for stateful minting, as in `vesselIdGenerator`.
- Use `Supplier` when a component asks for a value anew for an operation and
  leaves how it is obtained open. A nearby-cell picker requests
  `searchRadiusSupplier` for each search and reads `maximumWidening` as a
  current setting. Choose a suffix for the role it conveys.
- Match role suffixes in the factory fields and reporter-taking parameters that
  configure them, as in `fishingEventDurationSupplier`. Parameters on
  plain-value overloads name the quantity, as in `fishingEventDuration`.
- Resolve results at the point of use where possible. When a component holds
  both a callable and its result, give them distinct names (such as
  `destinationSource` and `destination`). When `Source` only distinguishes two
  fields within a component, keep the quantity name in the factory field and
  helper parameter, as in `destination`.
- Keep similar concepts visibly distinct (the trip cost paid, the travel cost in
  the valuation, the route cost).

## Factories and their components

Name a factory after its `Factories` helper, exactly: `doFallback` returns a
`DoFallbackFactory`, and `in` an `InFactory`. We choose the helper's name but
not always its component's, and someone reading a scenario's YAML pairs the
factory with the helper. Rename the two together.

A helper that only fills in another helper's inputs returns that helper's
factory: `today()` is `dateOf(now())`, so it returns a `DateOfFactory`. Name any
other factory that several helpers return for what they have in common
(`fishingActionRecorder` and `fishingTripEndRecorder` return an
`EventRecorderFactory`).

A component class of our own takes the same name (`greedyPicker`,
`GreedyPickerFactory`, `GreedyPicker`). When a library class or a more general
type of ours already has that name, qualify it:
`bathymetricGridFromElevationValues` builds a `DefaultBathymetricGrid`, because
`BathymetricGrid` is the interface. When a class is more general than any one
helper, name it for what it is: `makeTrip` and `makeFishingTrip` both build a
`TripBlock`.

Return the concrete factory type so tests can reach its getters and
`toBuilder()`.

A helper that reads one property of a component takes the property's name,
without `get` (`getExpectedFishingEventDuration` →
`expectedFishingEventDuration`), and so does the class its factory builds.

A name says what its component is used for, as a guideline rather than a rule. A
component used for what it gives back (a grid, a price, a vessel function) takes
a noun naming that thing. A component called only for its side effects, such as
a `Steppable` or a task, should not take a plain noun (`vesselsAtPort`), which
reads as if it gave back the things it names. It takes a verb when it is a
one-off action (`createVesselsAtPort`, `landCatches`), and the name of the role
that acts when it is an ongoing process (`fixedCostCollector`,
`biomassDiffuser`). A noun can still fit a wrapper that arranges other
steppables or tasks (`steppableSequence`), or a component that steps and also
gives something back (a table it fills).
