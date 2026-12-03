# ADR 0003 — JDK core, Spring API, Next dashboard

Status: accepted. Date: 2026-12-04.

A framework-independent Java21 core is evaluated without a web server. Spring Boot is the optional HTTP/streaming application; Next.js/React is a separate UI consuming explicit DTOs. No database, Kafka, Redis, Kubernetes, paid API or real-money account is needed.

Reuse JUnit/jqwik for tests and JMH/JFR for measurement. Reuse framework HTTP/JSON support. Implement the bounded teaching exchange locally because an exchange platform brings a larger ledger/protocol surface and does not establish the challenge's simulation assumptions. Research decisions and source/license evidence are in RESEARCH.md; external projects' benchmark claims are not ours.

Pin Boot3.5.16 from Maven Central (latest observed3.5 patch on 2026-12-04), Maven3.9.11 via SHA256-verified wrapper, and frontend exact versions with lockfile. Context7 returned Boot3.5.9 documentation as the closest match for the initial3.5.8 query; no claim of exact3.5.16 documentation coverage.

Trade-off: more dependencies in API than a JDK HTTP server, but better typed contracts and integration testing. Revisit if deployment constraints or official tournament protocol justify another runtime. No paid or distributed service is justified by the present workload.
