"""Exercise the hosted limits against an isolated, running engine."""
import json
import os
import time
from urllib.error import HTTPError
from urllib.request import Request, urlopen

origin = os.environ["AMME_TEST_BACKEND"]
headers = {"Authorization": "Bearer " + os.environ["AMME_API_TOKEN"],
           "Content-Type": "application/json"}


def call(path, data=None, expected=200):
    request = Request(origin + "/api/" + path, headers=headers,
                      data=None if data is None else json.dumps(data).encode())
    try:
        response = urlopen(request, timeout=45)
    except HTTPError as error:
        response = error
    with response:
        payload = response.read()
        assert response.status == expected, (path, response.status, payload[:500])
        if expected == 200:
            return json.loads(payload), len(payload)
    return None, 0


config = dict(seed=42, steps=1000, strategy="ADAPTIVE_V2", regime="MIXED",
              latencySteps=2, feeBps=8, volatility=2.0, liquidity=30, defenseEnabled=True,
              marketModel="PERSISTENT_V2", arrivalsPerStep=2)
call("run", {**config, "steps": 5001}, 400)
call("run", {**config, "arrivalsPerStep": 3}, 400)
call("compare", {**config, "steps": 2001}, 400)


def run(steps):
    start = time.monotonic()
    request = {**config, "steps": steps}
    call("run", request)
    call("run", request, 429)
    call("compare", config, 429)
    while time.monotonic() - start < 45:
        state, _ = call("state")
        if state["status"] == "COMPLETED":
            break
        assert state["status"] != "ERROR", state.get("error")
        time.sleep(0.5)
    else:
        raise AssertionError("Run failed to finish within 45 seconds")
    final, size = call("export")
    snapshot = final["snapshot"]
    assert snapshot["step"] == steps
    assert snapshot["cash"] >= 0 and 0 <= snapshot["inventory"] <= 200
    assert snapshot["equity"] - 1_500_000 == (
        snapshot["realizedPnl"] + snapshot["unrealizedPnl"] - snapshot["fees"])
    assert size < 4_500_000, size
    print(json.dumps(dict(steps=steps, elapsedSeconds=round(time.monotonic() - start, 3),
                          exportBytes=size, equity=snapshot["equity"])), flush=True)
    return snapshot


run(1000)
# Let the hosted write bucket replenish after intentionally rejected mutations.
time.sleep(6)
first = run(5000)
time.sleep(6)
assert run(5000) == first, "Final snapshot diverged"
time.sleep(6)
result, size = call("compare", {**config, "steps": 2000})
assert len(result["results"]) == 5
print(json.dumps(dict(compareStepsPerStrategy=2000, strategies=5, bytes=size)))
