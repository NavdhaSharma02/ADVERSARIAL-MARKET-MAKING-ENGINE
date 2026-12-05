# Adversarial Market-Making Engine final release notes

## Presentation

The dashboard now uses the full name **Adversarial Market-Making Engine**. Its dark-plum theme keeps `#E5BDDF` as the primary accent, adds a subtle mauve and violet atmospheric background, softly lit panels and restrained highlights, retains separate positive/negative/warning colors, and uses an original market-signal SVG mark. The interface labels the seven views as Trading Overview, Market Terminal, Strategy Laboratory, Market Intelligence, Risk & Exposure, Performance Analytics, and Execution Audit & Replay.

## Targeted corrections

- `isPromotedPreset()` now includes the frozen `defenseEnabled` option. Tests check that changing each promoted feature breaks preset identity.
- Strategy form copy explains that the toxicity master flag does not override independent directional-defense and adverse-sizing options; the independent risk gate remains active.
- Browser QA reports intentional request aborts separately from unexpected console errors.
- Docker build contexts exclude existing archives and local dependency/build caches.

## Preserved behavior

Java execution, accounting, order matching, strategy formulas, frozen candidate settings, and historical financial evidence were not changed. The default sample remains seed 42, `PHASE3_PROMOTED_ADAPTIVE_V2`, −2,856 cents, 505 filled units, exact attribution, deterministic replay and passing invariants.

The held-out Phase III decision stays `PROMOTE ADAPTIVE_V2` relative to synthetic control; it does not establish absolute profitability. Phase II remains `RETAIN_CONTROL`.
