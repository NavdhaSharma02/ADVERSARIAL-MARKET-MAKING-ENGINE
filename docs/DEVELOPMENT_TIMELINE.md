# Development timeline

This timeline uses the repository's original committer timestamps, displayed in IST (UTC+05:30). Commit authorship and dates have not been rewritten. Some capabilities were delivered together; the same commit is listed under more than one milestone where that is the actual history.

| Milestone | Actual checkpoint and date (IST) | Evidence |
|---|---|---|
| Initial Java engine | `15bf9fc`, 2026-12-04 04:43 | Initial audited market-making engine, connected terminal and measured evaluation. |
| Matching and risk infrastructure | `15bf9fc`, 2026-12-04 04:43; refined in `6337feb`, 08:28 | FIFO book, ledger/risk contracts; Phase II public observation and exact attribution. |
| Market-making strategies | `15bf9fc`, 2026-12-04 04:43; Phase II platform in `7d360b7`, 09:18 | Baselines and adaptive strategy; later candidate boundary and configurable controls. |
| Adversarial simulator | `15bf9fc`, 2026-12-04 04:43; extended through `c51cb9e`, 22:46 | Seeded opponents, market regimes, stress and competitive experiments. |
| Financial attribution | `6337feb`, 2026-12-04 08:28 | Public-reference and exogenous-reference attribution with reconciliation evidence. |
| Quantitative experiments | `c51cb9e`, 2026-12-04 22:46; Phase III protocol frozen in `1346d3e`, 2026-12-05 00:56 | Phase II result retained control; Phase III candidate evaluated on a fresh validation set and one held-out set. |
| Dashboard implementation | Included in the initial delivery `15bf9fc`, 2026-12-04 04:43; Phase III UI evidence in `bfe1241`, 2026-12-05 00:04 | Seven views connected to Java REST/SSE APIs. |
| Independent audits | `c51cb9e`, 2026-12-04 22:46; release safety `bfe1241`, 2026-12-05 00:04 | Audit findings, regressions and release corrections preserved in the engineering and AI assistance logs. |
| Promoted configuration correction | `01d81a0`, 2026-12-05 08:32 | Default app, CLI, API and dashboard use the frozen promoted configuration; default sample parity was verified. |
| Orchid presentation and submission preparation | This release work was performed on 2026-12-05; final local commit identity and timestamp are in `deliverables/FINAL_GIT_INFO.txt`. | Product identity, palette, seven-view labels, tests, screenshots, documentation and local review packages. |

The initial checked-in project work began on December 4, 2026 in the local Git history. This document does not claim earlier work or independently authenticate who typed each line. Git records remain as committed; the final commit hash is external metadata because a commit cannot contain its own final hash.
