# Phase III evidence index

Evidence is organized by source revision and experiment. The original Phase I and Phase II files are preserved; Phase III raw results live only under `results/phase3/` or in the complete archive. Dates and timing use the recorded runner environment; values are synthetic cents, not real-market returns.

## Baseline and protocols

| Evidence | Location | Meaning |
|---|---|---|
| Reviewed R3 baseline hashes and historical package checksums | `results/phase3/baseline-manifest.json` | R3 is `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`; closure record is appended separately. |
| Phase II selected candidate settings | `results/phase3/evidence/r3-selected-candidates.json` | Copied R3 candidate settings; SHA-256 `32dcc77c01b5c5d65da5d85901bfceda970d9021d48cab16e26bb27706f73fd7`. |
| Phase III validation protocol | `experiments/phase3-validation-protocol.json` | Frozen prospective gates and matrix; SHA-256 `2b7941fedaa41d7b86fed3e91f5763914863a95490e33fbb7c7cbfb2620bb43f`. |
| Validation frozen plan | `results/phase3/validation/frozen-manifest.json` | Complete run matrix, seeds 50001–50050, source `6489405…`; plan was committed before running. |
| Final protocol | `experiments/phase3-final-protocol.json` | One-shot held-out design, SHA-256 `a130342c14e65bd5e21d7deebacc51df87e6d9a7ae83d4d9955eacb491b3d7c7`. |
| Final frozen plan | `results/phase3/final/frozen-manifest.json` | 14,000 planned rows, seeds 30001–30100, seven strategies × twenty cells; committed before evaluation. |

## Validation outcomes

| Evidence | Location | Meaning |
|---|---|---|
| Raw rows | `results/phase3/validation/runs.jsonl` | 4,000 exact observations; SHA-256 `c7b4f142219351f6e882bb83f8e2448b4ac350645f27dc643cb6093dc0fc3a05`. |
| Aggregate and eligibility | `results/phase3/validation/aggregate.json`, `selection-decision.json` | ADAPTIVE_V2 qualifies under the predeclared Phase III relative gates. |
| Paired seed-block analysis | `results/phase3/validation/paired-differences.csv` | Per-seed, equally weighted scenario-cell differences; bootstrap seed 900001. |
| Verification and replay | `results/phase3/validation/verification.json`, `determinism-replay/` | Exact plan coverage, invariant checks, attribution reconciliation, fingerprints and same-seed summary equality. |

## One-shot held-out outcomes

| Evidence | Location | Meaning |
|---|---|---|
| Raw rows | `results/phase3/final/runs.jsonl` | 14,000 result rows; SHA-256 `ad985557d1480aab846e6c9cd1791f0dd0cc2687c61fde1b5bc852153ee98142`. |
| Final decision | `results/phase3/final/decision.json` | `PROMOTE` ADAPTIVE_V2 relative to control; absolute profitability false; broad generalization false. |
| Final aggregate and paired data | `aggregate.json`, `paired-differences.csv` in the same directory | Both channels, portfolio results, risk/tail measures, CIs, regime/model breakdowns and baselines. |
| Run-once guard | `results/phase3/final/final-evaluation-consumed.txt` | Proves the reserved range was consumed exactly once by the frozen evaluation runner. |

## Release evidence

- Commands, test totals, build details, browser workflow, sample timings and known failed attempts: [`PHASE3_VERIFICATION.md`](PHASE3_VERIFICATION.md) and `results/phase3/verification.json`.
- Latest browser report and screenshots: `results/phase3/phase3-final-browser-qa.json`, `results/phase3/phase3-final-views/`.
- Seven previous dashboard views and Phase II screenshots remain under their original directories; they are historical and not overwritten.
- Task state: `results/phase3/task-status.json` and [`PHASE3_TASK_TRACKER.md`](PHASE3_TASK_TRACKER.md).
- Final commit, archive paths and checksums: [`PHASE3_HANDOFF.md`](PHASE3_HANDOFF.md), `AMME-Final-Archive-Verification.json`.

## Reproduction and interpretation

The run plans are frozen. To inspect without spending time, use the JSON/CSV aggregates. To reproduce validation, use a clean checkout at the validation source with its pinned Java/Maven versions and run `python scripts/run_phase3_validation.py --workers 4`; its plan covers 4,000 rows. Do not run the one-shot final script again: final seeds 30001–30100 have already been consumed. The final row file is auditable directly and is included in Complete archive. The compact Review archive includes its decision/aggregate/protocol/provenance, not the full raw row files.

The Phase II decision `RETAIN_CONTROL` remains unchanged. It was based on a different predeclared criterion and historical validation set. Phase III froze new criteria before its fresh validation. Phase III relative promotion means only that the candidate beat the synthetic control and passed the specified prospective gates; its mean exogenous P&L remains negative. TRENDING explains over 70% of positive aggregate paired advantage, limiting generalization. Public and synthetic exogenous valuation are separate channels; neither is asserted to be ground truth for real markets.
