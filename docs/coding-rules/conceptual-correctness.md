# Conceptual correctness

A design is conceptually correct when it corresponds to the world it models: it
carves nature at its joints, neither merging things that differ nor splitting
one thing in two. Judge a design or a fix by that, not by how small the change
is or whether the immediate symptom goes away.

- For each concept, state, rule and event, say what it is in the world, in words
  a domain expert would accept. Then compare: does the real thing have these
  properties, change when this changes, and depend on what this depends on? Does
  each actor know and do only what the real one could?
- Where the design departs from the world, it says so and why. A stated
  simplification is sound; an unstated one is a finding.
- Pure mechanism (a cache, an index, a message handler) has no counterpart and
  needs none, but it must not change what the model says about the world.

Particular cases:

- Name the concepts the problem touches, and what each one is, before choosing a
  fix.
- Give each distinct concept its own representation (a class, a predicate, an
  exception, an explicit empty case), even when folding two into one is the
  smaller change. Example: a "no path exists between two points" failure is not
  the same concept as "a path exists but the destination is illegal" or "a path
  exists but is too slow" — collapsing all three into a single boolean `false`
  (so an unreachable destination looks identical to a reachable-but-rejected
  one) discards information a future reader needs, even though it is the smaller
  diff. The right shape keeps "unreachable" as its own explicit failure (an
  exception, or a dedicated reachability check run first) rather than silently
  folding it into the same signal as "reachable but rejected".
- When a fix moves state or responsibility to another owner, check that it
  belongs there by what that owner is, not because it lives long enough or is
  within reach.
- When every fix you find is expedient — justified by "this solves the problem
  in front of us" rather than "this is what the concept actually is" — say so
  and raise the conceptual question before proceeding.

## Absence is not a default

A common way to collapse two concepts is to give missing state a plausible
value. "The vessel is not on a trip" is not "it departed just now"; "no trip has
started yet" is not "a trip that has lasted zero time"; "it has never departed"
is not "it departed long ago". Each such default makes one check serve two
different questions, and it turns a wiring error (asking about the current trip
when there is none) into a silently wrong answer.

When code reaches for a fallback (`x == null ? … : …`, `getOrDefault`, `orElse`,
a sentinel date or zero), stop and ask what the absence means:

- usually the caller is asking two different questions, which deserve two
  different checks (for example, one check for a trip that would leave now, used
  at departure, and another for the current trip, used at sea);
- or the absence is a wiring error, and the code should throw;
- or the absence is a case of its own in the domain, and it gets its own
  explicit representation (an empty `Optional`, a dedicated predicate such as
  "has started a trip today" that is false for a vessel that never made one).

A default is right only when it genuinely is the domain meaning, such as a
species with no price selling for nothing. Then say so in the Javadoc, so the
next reader knows it was a decision.

## Examples, acceptance criteria and tests

Each concrete case you write or build on is a claim about the world being
modelled. Check it with a **domain sentence**: what the case says about that
world, in the words of someone who knows the domain and has never seen the code.

- Write the sentence yourself, even for a case taken from a design note, a
  ticket or a review: being written down does not make it meaningful.
- Keep the case if the sentence makes sense for each thing as it is. If it only
  makes sense once a thing is reinterpreted as something else, that something
  else is a different concept.
- Judge sense apart from use. A sensible case that nothing uses yet can support
  a general design; a senseless one supports nothing.
- When the sentence is senseless, look for a sensible case that makes the same
  point. If there is none, question the generality the case was there to
  justify, and raise it before building on it.
- A test of pure mechanism uses plainly artificial names, so that it makes no
  claim about the domain.
