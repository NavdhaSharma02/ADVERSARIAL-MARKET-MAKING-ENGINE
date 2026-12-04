# Deployment and reproducibility

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Java21, Python3 (for system/report scripts), make, curl or wget (wrapper), and internet for initial Maven artifacts are required for core build. Maven3.9.11 is downloaded by the checked-in Apache wrapper and SHA256-verified. No system Maven or credentials are required. `scripts/env.sh` respects JAVA_HOME and discovers the tested local Temurin installation on this host; on another machine set JAVA_HOME to Java21.

`make run` builds, executes tests, runs a2,000-step synthetic ADAPTIVE/MIXED sample twice, checks equality and saves results/sample.json. `make test` runs unit/property tests and checks submission format. `make benchmark`, `make jmh`, `make profile` produce separate financial/full-engine, JMH and JFR artifacts. Results always state input assumptions. `make server` starts the API; `make dashboard` installs locked frontend dependencies and starts development UI in another terminal. `make demo` invokes `docker compose up --build`. Stop via Ctrl+C and `docker compose down`.

The Dockerfile builds/tests Java from source and runs as an unprivileged user. Dashboard container builds from its lockfile. Registry manifest digests pin base images, not moving tags. Compose publishes to loopback only. Local default API bind is loopback. No TLS/authentication or internet deployment is claimed; there is no external service provisioning. Do not expose the terminal to untrusted networks.

Cold builds include dependency downloads and require network access; warm builds reuse Maven/npm caches. Java/container runtime installation and image downloads are prerequisites reported separately from core build timings. Container execution is only verified when actual logs show it, not merely when files parse. Exact evidence and limitations appear in BENCHMARKS.md and FINAL_AUDIT.md.

Reproducibility is source/dependency pinning plus deterministic financial output for fixed inputs and JDK. JVM timings, timestamps, hardware and GC naturally vary. No binary-identical cross-platform build or universally bounded build latency is claimed. Container tag-to-digest observations and Maven wrapper checksum are recorded in source. External repository outage can still block a fresh build.

Submission freeze: inspect `git status`, complete tests, commit verified files before the coordinator's calendar cutoff, then copy `git rev-parse HEAD` into the coordinator message. A commit cannot normally contain its own final hash. SUBMISSION.md may name the reviewed base commit and explicitly explain that convention; the independently supplied frozen target SHA identifies the submitted tree. Never modify or push the frozen branch after cutoff. No remote push is performed without authorization.
