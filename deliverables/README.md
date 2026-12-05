# Orchid delivery index

These local files support the Yubi Problem 3 submission. They do not replace the configured GitHub repository or mean that a submission has been sent.

| File | Purpose |
|---|---|
| `COORDINATOR_SUBMISSION.md` | Ready-to-copy candidate/repository/frozen-commit message. Its SHA is populated from `FINAL_GIT_INFO.txt` after the final commit. |
| `SUBMISSION_CHECKLIST.md` | Candidate actions and local submission checks. |
| `FINAL_RELEASE_NOTES.md` | What changed in the Orchid presentation release. |
| `FINAL_VERIFICATION_REPORT.md` | Actual local verification, result summary and remaining limits. |
| `ASSESSMENT_COMPLIANCE.md` | Requirement-to-evidence summary against the attached Yubi PDF. |
| `TECHNICAL_DEMO_GUIDE.md` | Short workflow for demonstrating the real application. |
| `FINAL_GIT_INFO.txt` | Actual local commit, branch and remote observations after commit. |
| `SHA256SUMS.txt` | Archive and selected delivery checksums; generated after package creation. |
| `browser-qa.json` | Actual final Playwright run against Docker Compose. |
| `screenshots/` | Fresh screenshots from that run; no chart or financial values were mocked. |
| `../ORCHID-Reviewer-Evidence.zip` | Compact evidence pack. |
| `../ORCHID-Source.zip` | Source/build/test snapshot. |
| `../ORCHID-Complete-Delivery.zip` | Source, documentation, experiment evidence and Git history bundle. |
| `../ORCHID-Archive-Verification.json` | Per-archive manifest, checksum and integrity verification. |

Exact archive hashes are recorded in `../ORCHID-Archive-Verification.json`; regenerate them after any release commit.

The initial reference images are design guidance, not application screenshots. `screenshots/01-trading-overview.png` through `09-promoted-configuration.png` were captured from the running Orchid app. The additional tablet and disconnected screenshots document responsive and error states.
