# Final delivery report

AMME Phase III closure is locally release-ready after the final commit, clean-checkout evidence-preservation check and archive verification are recorded below. External publication and official submission are not performed.

## Decision

- Historical Phase II: `RETAIN_CONTROL` under the original gate; unchanged.
- Prospective Phase III: `PROMOTE` ADAPTIVE_V2 relative to ADAPTIVE_CONTROL after one held-out experiment.
- Absolute profitability: **not established**. V2 mean exogenous P&L is −4,870.72 cents/run (95% seed-block CI −5,934.96 to −3,813.74). Control is −14,017.92 cents/run. Paired improvement is +9,147.19 cents (95% CI +9,034.00 to +9,263.06).
- Generalization: limited; TRENDING accounts for more than 70% of positive paired advantage.

## Verification summary

79 Java/JUnit methods, 5 jqwik properties/890 generated checks, 3 frontend tests, TypeScript, production build, REST/SSE, Compose health and full browser workflow passed on recorded source revisions. Exact commands, environment, exit status, timing, failures and limits are in `PHASE3_VERIFICATION.md` and `results/phase3/verification.json`.

## Release metadata

- Starting revision: `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`.
- Validation source: `6489405fff9d7b45eea5b6b5ebfb88716390a1f9`.
- Final evaluation source: `9539696f8dd461fad97a09260ab99dcfa3e715d9`.
- Tested source revision: `e59399aa37575958c95583995d0f7d594e7353ec` (clean checkout, final docs and evidence revision).
- Final local release SHA: obtain with `git rev-parse HEAD`; the external release metadata records the exact value because a commit cannot contain its own SHA.
- Complete archive and Review archive checksums: see `AMME-Final-Archive-Verification.json` after packaging.

No claim is made that the local release has been pushed, that external reviewer access works, that the project owner has personally reproduced every technical result, or that Yubi tournament compatibility is verified.
