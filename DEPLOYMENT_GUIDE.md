# AMME on Railway and Vercel Hobby

The dashboard serves its seven views and three historical JSON artifacts from Vercel. Only a signed-in visitor who explicitly connects or takes a live action sends a request to Railway. The Java service hosts a single shared, in-memory simulation. Use a dedicated instance for this demo and share the demo password only with intended viewers.

## Railway

1. Select the `deployment/railway-vercel` branch for the backend service. Keep the repository root and Dockerfile build. Keep a single replica and a 512 MiB container limit if available. The Dockerfile runs Java with a 256 MiB heap.
2. Keep Serverless enabled and redeploy for the setting to apply. Enable a public HTTPS service domain for the Vercel proxy. Leave the start-command override empty so the Docker entrypoint runs. Spring binds to `0.0.0.0` in the image and uses Railway's injected `PORT` (8080 when absent). If configuring a deployment readiness check, use `/api/health`. Remove recurring external health checks, cron calls, and uptime monitors.
3. Set the Railway variables below. Set a compute hard limit in the Railway workspace Usage settings within the $5 monthly allowance, accounting for any fixed subscription or other charges shown on the bill. Verify the effective cap in the workspace before enabling the live demo. A compute limit stops workloads when reached. If the account cannot enforce your total budget, leave the demo static. See [Railway cost controls](https://docs.railway.com/pricing/cost-control) and [Serverless behavior](https://docs.railway.com/deployments/serverless).

| Variable | Value |
| --- | --- |
| `AMME_HOSTED_PRODUCTION` | `true` |
| `AMME_API_TOKEN` | Secret shared with Vercel. Generate with `openssl rand -hex 32`. Accepted hosted format is 32–256 letters, digits, underscores or hyphens. |
| `PORT` | Railway supplies this. |
| `JAVA_TOOL_OPTIONS` | Image default is `-Xmx256m -XX:+ExitOnOutOfMemoryError`. Retain the heap cap if overriding. |

Hosted startup fails when the bearer is missing or invalid. All requests except exact GET/HEAD `/api/health` require the bearer. The app applies the same guard even when an alternate path reaches Spring. The public Railway edge can wake the service before the application rejects a request. Share the dashboard URL and avoid publishing the Railway URL in the UI. Application auth can prevent expensive processing after a direct request reaches the service. It cannot prevent a platform wake or enforce the billing cap.

## Vercel

1. Import the repository using a Hobby account. Set project root to `dashboard`, framework to Next.js, install command to `npm ci`, and build command to `npm run build`. Choose Node.js 24.x. Point the deployment at `deployment/railway-vercel` or use a branch preview with variables scoped to that branch. Verify the selected branch before promoting any preview.
2. Add these variables for the target environment. Configure values in Vercel settings and redeploy. Keep them out of source, build output, and `NEXT_PUBLIC_*`.

| Variable | Value |
| --- | --- |
| `BACKEND_URL` | Railway HTTPS origin, such as `https://example.up.railway.app`. Omit `/api`. |
| `AMME_API_TOKEN` | The exact Railway bearer. |
| `DEMO_ACCESS_PASSWORD` | A separate random password of 16–256 characters. |
| `SESSION_SECRET` | An independent signing key. Generate with `openssl rand -hex 32`. |
| `VERCEL` | Vercel supplies this. Enable automatic exposure of system environment variables if disabled. |
| `AMME_LOCAL_DEMO` | Leave unset on Vercel. |

The Node.js route accepts only `health`, `state`, `export`, `stream`, `run`, `control`, and `compare` with their expected methods. It refuses upstream redirects and forwards neither browser cookies nor browser authorization headers. Sessions expire after one hour and use a signed, host-only, HttpOnly, Secure, SameSite=Strict cookie in production. Writes require both an exact same-origin request and the session's CSRF token. Login attempts have a per-function-instance limit of 12 per minute. Use a strong password because an in-memory limit is neither shared across instances nor persistent. Rotate `SESSION_SECRET` to invalidate existing sessions, including when rotating the shared demo password.

The Vercel function duration is 60 seconds and the hosted upstream request deadline is 45 seconds. The engine's SSE window is 25 seconds, capped at two simultaneous consumers. It emits changed state only. The browser closes the stream on explicit disconnect, sign-out, or hidden-tab transition. A failed connection retries twice after 2 and 5 seconds. A normal close without an active run requires an explicit reconnect. A restarted instance returns IDLE with empty history. There is no polling loop and writes are never retried automatically. See [Vercel Node.js versions](https://vercel.com/docs/functions/runtimes/node-js/node-js-versions), [streaming support](https://vercel.com/docs/functions/streaming-functions), and [function limits](https://vercel.com/docs/functions/limitations).

The backend rate limit is 24 requests in a burst with four added per second. Mutations have a second bucket of six with one added every two seconds. Both are per engine and independent of forwarded IP headers. Hosted POSTs require a bounded Content-Length up to 8 KiB. Hosted runs allow 5,000 steps and at most two opposing arrivals per step. Comparisons allow 2,000 steps per strategy across five strategies. A run, replay, or comparison shares the engine's execution capacity. Stop a running or paused simulation before beginning another. Local CLI limits and strategy behavior are unchanged.

The files under `dashboard/public/research/` are frozen copies of `results/benchmark.json`, `results/phase2/continuation/publication.json`, and the combined Phase III validation and final decisions from `results/phase3`. They are available without a session. Update them only by explicitly publishing new historical evidence.

## Local and hosted smoke checks

- Local development uses `make server` and `make dashboard` in separate terminals, or `docker compose up --build`. The local dashboard uses the explicit `AMME_LOCAL_DEMO=true` flag and binds to loopback through the documented commands. Keep local mode off any externally accessible deployment.
- Run `make test` and `make run` from the repository root. Run `npm test`, `npm run typecheck`, and `npm run build` in `dashboard/`.
- To test a hosted-mode build locally without real credentials, use a separate sandbox and generate throwaway values.

```bash
export AMME_API_TOKEN="$(openssl rand -hex 32)"
export DEMO_ACCESS_PASSWORD="$(openssl rand -hex 16)"
export SESSION_SECRET="$(openssl rand -hex 32)"
export AMME_TEST_BACKEND=http://127.0.0.1:18089
export AMME_TEST_DASHBOARD=http://localhost:13009
docker build -t amme-hosted-test .
docker run --rm -d --name amme-hosted-test --memory=512m --memory-swap=512m --cpus=1 \
  -p 127.0.0.1:18089:8080 -e AMME_HOSTED_PRODUCTION=true -e AMME_API_TOKEN amme-hosted-test
# Start in a second terminal with the same environment
(cd dashboard && npm run build && BACKEND_URL="$AMME_TEST_BACKEND" npm run start -- -p 13009)
# After the two services are ready
(cd dashboard && node tests/deployment-qa.mjs)
# Use a fresh engine for the workload check so rate limits start replenished
docker restart amme-hosted-test
# Wait for the single readiness check to return 200 before proceeding
curl --fail "$AMME_TEST_BACKEND/api/health"
python3 tests/integration/hosted_workload.py
docker exec amme-hosted-test cat /sys/fs/cgroup/memory.max /sys/fs/cgroup/memory.peak
docker stop amme-hosted-test
```

After cloud rollout, verify a signed-out page load and all historical views generate zero Railway requests. Then unlock the local session and click **Connect live engine**. Check the first SSE event, start and complete a run, disconnect, and confirm the upstream request closes. Leave both services without traffic for Railway's idle interval and verify the next live connect wakes the engine. Confirm an unauthorized request to the Railway state endpoint returns 401. Run only a small workload for this initial cloud smoke check.

## Rollback

Disable live access by removing `DEMO_ACCESS_PASSWORD` from the Vercel deployment environment and redeploying. Static research remains available. Restore the last verified protected Vercel and Railway deployments together if a release fails. If the previous backend predates bearer enforcement, disable its public networking or stop it before restoring it. Rotate the bearer in both services if exposed, and redeploy both with matching values. No data migration is required. Export any simulation results you want to keep before a restart.

## Local verification results

The engine Docker image built and started using its injected port. A second invocation with hosted mode enabled and the bearer unset failed during startup. The isolated engine used one CPU, a 256 MiB JVM heap, and a cgroup limit of 536,870,912 bytes. The memory peak after the tests was 187,015,168 bytes (178.4 MiB), with zero cgroup OOM events.

| Workload | Local result |
| --- | --- |
| 1,000-step persistent-liquidity run | 2.59 seconds, 635,681-byte export |
| 5,000-step run at two arrivals per step | 11.09 seconds, 2,194,047-byte export |
| Repeat of the 5,000-step run | 11.05 seconds, identical final snapshot |
| Maximum comparison | Five strategies at 2,000 steps each |
| Oversized or overlapping runs | Rejected |
| Existing Java and frontend regressions | 86 Java tests, including 890 generated property cases, and six frontend tests passed |

Local Chromium exercised every dashboard view before and after authorization. It observed zero live requests during public browsing and sign-in, then completed a run via the REST/SSE proxy. The browser recovered from one injected 503, closed the stream on disconnect, and restored the login prompt on sign-out. The checks covered direct API denial, forged session rejection, origin and CSRF checks, login cookies and the global engine rate limit. An engine restart returned IDLE with empty history.

The hosted route and stream timings fit the documented Vercel Hobby function limits. The runtime build was tested with Node 24 in a local container. Actual Vercel ingress, Railway cold-start latency after this change, and monthly billing were not measured. The browser 503 test simulates a cold-start symptom. The container restart checks actual process state loss.
