# ADR 0002 — Integer cents and long-only funded trading

Status: accepted. Date: 2026-12-04.

Cash, price and fees use checked integer arithmetic; quantity uses whole units. Estimators may use double, but an outward-rounded tick-aligned quote crosses into the financial boundary. This separates statistical approximations from ledger conservation.

Alternatives were arbitrary BigDecimal everywhere (clear decimals but more allocation), doubles (unsafe ledger parity), or third-party financial pricing suites (unnecessary instrument complexity). One asset and no borrowing or short selling simplify capital constraints and make adversarial invariants independently testable. Seeded initial inventory has an explicit initial cost and valuation; it is not free profit.

Fee rounding must be conservative when reserving cash: possible partial executions can each round up. Overflow must reject before state mutation, not wrap. Average cost accounting is documented in core design; exact financial reconciliations take precedence over speed.

Disadvantages: asset/FX scales and fractional shares require a richer unit model. Revisit for additional instruments, fractional lots, or a tournament mandate for leverage; do not silently switch units.
