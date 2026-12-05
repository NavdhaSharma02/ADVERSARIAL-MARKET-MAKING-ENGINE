# Assessment traceability — final local delivery

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Primary source: supplied **Yubi Engineering Campus Challenge: Guidelines & Protocol**, four pages. Read completely before implementation and re-read during the Phase III closure audit on 2026-12-05 (PDF SHA-256 `7d96cb768d37494f426bca90899476add0c318b155c93fad4fd783b0722d4ce8`). A copy is included in the local complete review archive; no external link is claimed. PASS means implemented and exercised in the stated local scope, not official tournament acceptance. No real-market profitability or formal verification is implied.

Current correction-cycle evidence supersedes older row-specific totals below where source revisions differ. Orchid presentation changes are tracked separately from the frozen financial evidence. After the final UI changes, exact Java/frontend/browser/Docker test totals, submission word count and archive checksums are recorded in `docs/ORCHID_FINAL_VERIFICATION.md` and `deliverables/ORCHID-Archive-Verification.json`. The preceding AMME release baseline remains `results/release-closure/verification.json`; those earlier counts are historical and are not represented as final Orchid verification.

## Exact assessment mandates

| Exact requirement / page | Interpretation and actual implementation | Sources / automated evidence / command | Status and remaining limitations |
|---|---|---|---|
| “Adversarial Market-Making Agent” (1) | Five Java quoting policies, finite FIFO simulator, public-flow defense and opposing agents | strategy/, simulation/, adversarial/;279 scenario rows; `make benchmark` | PASS local; mean adaptive net+45.78, but all mean excess vs buy-and-hold negative; real/tournament profitability unverified |
| Tournament “real-time leaderboard” and live final (1) | ExchangeAdapter and local MatchingEngine; official adapter checklist | adapter/; TOURNAMENT_INTEGRATION | BLOCKED: no official protocol, sandbox, instrument/rate/fee rules or dataset |
| “Sunday, 5:00 PM IST” (1–2) | Freeze exact coordinator-approved commit before cutoff | SUBMISSION; DEPLOYMENT; git log | BLOCKED: Sunday has no calendar date; coordinator confirmation required; no push performed |
| Candidate/roll/problem/repository/frozen SHA (1–2) | Navdha Sharma, VIT Vellore, 23BCT0133, Problem 3, configured NavdhaSharma02 origin | SUBMISSION; `python3 scripts/check_submission.py`; `deliverables/FINAL_GIT_INFO.txt` | PARTIAL pending final commit and external confirmation of reviewer access; no push or submission is claimed |
| Root README.md/SUBMISSION.md/Dockerfile/src/tests (2) | Required roots plus Maven, dashboard, configs/results/docs and executable system tests | root tree; current 86 Java tests including property checks; root HTTP/replay/scenario scripts | PASS |
| “within 3 minutes” (2) | `make run` compiles production code, evaluates the sample, verifies per-step invariants and deterministic replay, and saves JSON | Makefile; prior empty-cache record and release-closure verification | PASS — prior clean-checkout/empty-cache evidence is 26.17s; this correction cycle measured 4.09s with compiled dependencies. Full tests run separately. Current clean-checkout timing is recorded in the closure JSON. |
| “Strict Dependency Pinning” (2) | Exact Maven parent/plugins/libraries, SHA256 wrapper, exact npm lock/runtime and digest-pinned container bases | pom/.mvn; package-lock; Dockerfiles; actual Compose build/start | PASS observed Linux/container builds; OS/network availability still prerequisite |
| “Empirical Proof via Invariant Verification” (2) | Book/ledger/reservation checks each step; oracle/property/API/system/adversarial tests | INVARIANTS; TESTING; verification.json; `make test` | PASS empirical; not formal proof or remote-exchange recovery proof |
| “Dynamic & Adversarial Generalization” (2) | Mathematical public-only strategies, disjoint seeds, individual/mixed adversaries, cost/latency/stress/ablation evaluation | Strategies; PublicMarket; OpponentModel; calibration/benchmark/stress JSON | PASS local unseen-seed evidence; not a calibrated real-market simulator |
| “Codebase Freeze post-5:00 PM IST” (2) | Local checkpoints only; final hash supplied separately; no post-cutoff push | DEPLOYMENT and final delivery instructions | PARTIAL external process: coordinator date/access/freeze action remains |
| “800 words max” (3) | Eight-section report with required candidate header | SUBMISSION; `python3 scripts/check_submission.py` | PASS; exact PDF section labels and automated word-count/header check; checker is authoritative |
| Sections1–5 problem/usecase/UI/architecture/invariants (3) | Actual implementation, equations, data structures, runtime and scope | SUBMISSION + linked detailed guides | PASS local write-up |
| Section6 quantitative results/environment (3) | Honest financial losses/variance, actual JMH/full-step/JFR/scale measurements | BENCHMARKS; results; verification | PASS measured; shared-host timing and synthetic assumptions disclosed |
| Section7 trade-offs and10× limits (3) | 2k→20k length,3 seeds/scale; filled100k stress; identity retention/source and sampling evidence | SCALABILITY; benchmark/stress/JFR artifacts | PASS — run-length and arrival-intensity scaling measured; bounded-stream saturation checked in completion evidence |
| Section8 AI tools+genuine flawed logic/fix (3) | Codex/T3 gpt-6.1-sol disclosure; actual independent overflow/clock/replay/UI/SSE/Docker findings and regressions | AI_ASSISTANCE_LOG; source/test history | PASS; AI-executed work not attributed to candidate personal review |
| Correctness35%, rigor25%, performance20%, defense20% (4) | Independent gate, reproducible pinned runs, measurements and comprehensive teaching/defense material | INVARIANTS; TESTING; ADRs; BENCHMARKS; TECHNICAL_DEFENSE | PASS deliverables; candidate's actual mastery is not demonstrated by generated documents |

## Extended brief traceability

| Requirement group | Implementation / relevant tests / verification | Status and limitations |
|---|---|---|
| Tick/lot, FIFO, limits/markets, partial/cancel/amend/expiry/STP/IDs | OrderBook, MatchingEngine, Order/Money; OrderBookTest/stateful oracle; `make test` | PASS; default simulator tick/lot1; custom increments through core constructor |
| Deterministic duration/seed/regimes/shocks/liquidity/latency/fees | Simulator, SimulationConfig, OpponentConfig; replay/scenario/property tests | PASS local model; regular LP refresh and counterparty funding are stylized |
| Fairness/no hidden strategy data/no guaranteed fills | PublicMarket interface; actual finite matching; common exogenous streams | PASS public boundary/FIFO; PARTIAL realistic fairness: refresh/competitor-latency sensitivities remain |
| Fixed/inventory/volatility/AS baselines | Strategies/StrategyParameters; independent numerical/parameter tests; paired225 rows | PASS approximations documented; no AS optimality claim |
| Adaptive fair value/volatility/inventory/spread/calibration | Weighted touch, EWMA, skew/sizing, cost/delay/depth buffers; calibration grids and feature ablations | PASS local; structural arrival-intensity estimation not implemented |
| Seven opposing roles plus defensive patterns | OpponentModel/Config; every individual behavior and mixed schedules | PASS synthetic agents; no real-world abuse classifier claim |
| Dedicated toxicity/evidence/markouts/false labels/economic ablations | ToxicityMonitor/MarkoutTracker; AnalyticsTest; raw detection/markout summaries | PASS heuristic diagnostic; no calibrated probability or optimal withdrawal policy |
| Independent risk/reservations/accounting/emergency stop | RiskManager/Ledger/FillProcessor/Simulator.stop; overflow/duplicate/risk/circuit tests | PASS supported passive local model; no shorts/leverage/remote async settlement |
| Twenty invariants/concurrency and failure boundaries | INVARIANTS table; assertions; generated oracle; concurrent API controls/readers | PASS empirical scope; arbitrary shared core mutation unsupported |
| One writer/backpressure/slow observers | SimulationService; immutable state;16 stream slots; sampled400-history; gzip startup regression | PASS local; hostile HTTP flood/client saturation unverified |
| Seven real dashboard views/controls/config/comparison/export/replay | Next app/types; REST/SSE; browser-qa script and actual screenshots | PASS container browser workflow; zero axe violations; no manual screen-reader/previous visual baseline |
| Financial/system results/multiple seeds/JMH/JFR/10× | CLI/benchmarks/scripts;225+54+6 rows; filled100k; complete2-fork JMH | PASS measured; no annualized return Sharpe, peak-heap or hard-tail claim |
| Historical replay adapter | Seed/config local replay; separate ExchangeAdapter boundary | PARTIAL optional: no compatible historical dataset adapter implemented |
| Maven wrapper/pinned builds/Docker/Compose/Actions | Actual cold/warm/build/test and Compose startup; SHA-pinned CI configuration | PASS local/container; remote Actions execution unverified |
| Required learning guides/ADRs/source map/AI log/interview/resume | Complete docs catalogue; code and evidence links; actual chronological log | PASS documents; personal study/review remains candidate responsibility |

## Assessment inconsistencies

The channel example calls Problem4 a Low-Latency Smart Order Router, while the list names Problem4 AI Voice Agent Safety. Invariant examples reference nonexistent Problems7/10 and associate double-fills with Problem4. These are illustrative inconsistencies, not extra problem statements. This project selects Problem3. No official API or real-market dataset was silently invented. The self-hash issue is disclosed in SUBMISSION/DEPLOYMENT; the final delivered SHA is supplied outside the commit content.

## Phase II foundation

This table preserves the reviewed Phase I assessment evidence. Phase II foundation verification is recorded in PHASE2_TASK_TRACKER and FINAL_AUDIT. Official protocol and coordinator confirmation remain external.

## Phase II continuation

The original assessment matrix above remains scoped to the assessment. The continuation adds a seed-protected experimental comparison, exact reference eligibility and additional dashboard diagnostics. Current evidence and remaining limitations are classified in `FINAL_AUDIT.md` and `PHASE2_TASK_TRACKER.md`. No official tournament compatibility, live profitability, coordinator access or submission is asserted.

## Phase III closure status addendum

This addendum supplements the original assessment traceability matrix; it does not replace its requirement text. The local Phase III release has a Java 21 FIFO simulator, adversarial strategies, independent risk/accounting, deterministic tests, seven connected dashboard views, frozen and reproducible experiment evidence, one-command execution, a sub-800-word eight-section `SUBMISSION.md`, AI assistance disclosure and a verified review package. Local tests and browser evidence are listed in `PHASE3_VERIFICATION.md` and `results/phase3/verification.json`. Requirements that remain partial or blocked are official Yubi tournament protocol/API, external reviewer/repository access, official deadline/timezone, official submission and proof of absolute market-making profitability. The Phase III result is relative only; no real-market performance or tournament compatibility is claimed.


## Orchid presentation closeout (2026-12-05)

Current candidate-facing identity is Navdha Sharma, 23BCT0133, VIT Vellore; the configured origin matches the supplied candidate repository. The root assessment files remain present. The current checker reports 703/800 words and all required sections. Latest local sample, Java/frontend tests, Compose QA and screenshots are summarized in `RELEASE_CLOSURE_VERIFICATION.md` and `deliverables/FINAL_VERIFICATION_REPORT.md`. The final commit hash, external remote access, Sunday cutoff date/timezone and official submission remain external confirmation tasks. Historical Aayush-labelled reports and Git author records were retained as historical evidence, not substituted for current identity.
