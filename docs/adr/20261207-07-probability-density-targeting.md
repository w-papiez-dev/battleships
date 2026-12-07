# Probability density map, not Monte Carlo

**Context.** A shot must be chosen well within the 500 ms limit, and the strategy must be easy
to explain.

**Decision.** `TargetingMap` scores cells by probability density: every placement of a ship
still afloat that agrees with what is known adds weight to the unknown cells it covers (at most
about 1600 placements per move, a few ms). Rejected: Monte Carlo sampling of whole fleets; it
might gain 1-2 shots per game but costs time against the limit and adds complexity.

**Consequences.** Fast, explainable shooting.

**Status.** Revisit only if measurements show it is needed.
