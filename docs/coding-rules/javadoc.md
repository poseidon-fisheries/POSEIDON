# Javadoc conventions

## Layout

Prettier leaves Javadoc as written, so lay it out by hand:

- Wrap at 80 columns. A single `{@link …}` too long to fit gets a line of its
  own.
- Start each new paragraph with `<p>` on its own line.
- Write lists as `<ul>`/`<ol>` with one `<li>` per item, and keep `<pre>` blocks
  verbatim.
- Align the descriptions of consecutive `@param` tags, and hang continuation
  lines under the description:

  ```java
     * @param currentDisposition    the disposition so far, refined further by
     *                              this step
     * @param availableCapacityInKg how much hold capacity remains
     * @return the disposition after this step, starting from {@code grossCatch}
     *         entirely retained
  ```

## Checking

Any Javadoc problem except a missing comment fails the build, links included.
After editing Javadoc or renaming or moving a class or method it links to, run
`./gradlew :module:javadoc`. `./gradlew build` runs it for every module.

## The component/`Factory`/`Factories` triplet

The pattern itself is in `factories-and-scenarios.md`. Each part of the triplet
is documented in one place. Within the triplet, every doc comment except the
component's and the level base classes' is a pointer, not prose:

- **The component class** (the class doing the work, e.g. `Constant`) carries
  the behaviour: what it does, its semantics, its edge cases. Put a component's
  depth here, not on the triplet's other classes.
- **The `Factory` subclass** (the YAML bean) gets a one-line pointer and no
  behaviour:
  `A {@link GlobalLevelFactory} counterpart of {@link Component}, built via {@link Factories#method(Factory)}.`
  Name the level factory the class's ancestry is rooted in
  (`GlobalLevelFactory`, `SimulationLevelFactory`, `AgentLevelFactory`,
  `DerivedLevelFactory` in `core`), walking past any intermediate template base
  that is not itself one (`AbstractQuantityFactory`). The "built via" half is a
  real `{@link}`, not `{@code}`, and depends on what builds the component:
  - **One method, however many overloads** (the common case, so check it first):
    link straight to it. Name one overload's erased parameters if it is
    overloaded (`{@link Factories#method(Factory)}`); Javadoc renders the label.
  - **Several overloads of one name each build it**: link the class with a
    label, `{@link Factories Factories.method(...)}`.
  - **Several method names build it**: combine them in one label,
    `{@link Factories Factories.fuelTank(...)/Factories.fullFuelTank(...)}`.

  Check what each overload actually returns. `constant(T)` and
  `constant(Factory)` both return the same `ConstantFactory`, so it gets a
  class-level link.

- **Scope semantics** are explained once, on each level base class, never
  restated on a leaf factory: the `{@link GlobalLevelFactory}` in the pointer is
  enough, with no separate "Scope:" line. The helper's `@return` links the same
  way:
  `@return a {@link GlobalLevelFactory} for a {@link Component} that always returns {@code true}`.
- **The static `Factories` helper method** is what scenario code calls and
  autocomplete surfaces. Document `@param` and `@return`, plus `@see Component`
  for the behaviour.
- **The `Factories` class** gets one or two sentences naming what its methods
  produce ("Factories for `Provider`s that always return a fixed value.").
  Describe the category rather than list the members: if a sentence would need
  editing whenever a sibling class is added, it is a list, and goes stale.

## Package descriptions

Every package in main code has a `package-info.java` explaining what the package
is for and how its classes work together, at whatever length that takes. What
one class does stays in that class's Javadoc. When the package has a `Factories`
class, link to it, and leave the factory pattern to a link to `Factory` or
`Scenario`.

Say first what the package is for, in words a scenario author can follow: what
it stands for in the modelled world or, if it stands for nothing there, what it
lets a model do. When the description also explains how the package is built,
put that in paragraphs of its own.

Explain what happens, and name a class only in saying what it does there.
Describe interchangeable classes, such as the kinds of picker, by what they have
in common. If a sentence would need editing whenever a sibling class is added,
it is a list, and goes stale.

A subject that crosses packages has a page in `docs/how-it-works/`. The
description explains its own package's part and names the page by path, as
`{@code docs/how-it-works/<name>.md}`.

## Every public and protected member

Every public or protected member of a class you touch gets a short Javadoc
comment: constants, constructors, fields and methods, including the protected
constructor or helper field of an abstract base meant for subclassing.
Package-private and private members stay undocumented unless their behaviour is
not obvious.

The exception is a trivial override of a documented method, such as
`newInstance(scope)` or a plain `get()`, `test()` or `apply()`: Javadoc inherits
the comment. An override with an edge case, a surprising choice or a deviation
from its interface gets its own comment. The bar is whether a reader of the
inherited doc alone would be misled.

## Javadoc stands alone

Javadoc and comments never point to a design document, an invariant number or a
section number: design notes are not part of POSEIDON and may not survive, while
code outlives them. State the rule and its reason in the comment itself. The
same goes for commit messages.
