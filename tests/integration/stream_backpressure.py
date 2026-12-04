#!/usr/bin/env python3
"""Verify bounded live subscribers and simulation progress with unread streams."""
import http.client
import json
import os
from pathlib import Path
import time
import urllib.error
import urllib.request

base=os.environ.get("AMME_API", "http://127.0.0.1:18085")
host=base.removeprefix("http://").split(":")
connections=[]
def request(path, body=None):
    data=None if body is None else json.dumps(body).encode()
    req=urllib.request.Request(base+path,data=data,headers={"Content-Type":"application/json"})
    with urllib.request.urlopen(req, timeout=20) as response:return json.load(response)

try:
    request("/api/control",{"action":"reset"})
    config=dict(seed=42,steps=100,strategy="ADAPTIVE_V2",regime="MIXED",latencySteps=2,
                feeBps=1,volatility=2,liquidity=30,defenseEnabled=True)
    baseline_start=time.monotonic()
    request("/api/run",config)
    baseline={}
    for _ in range(300):
        baseline=request("/api/state")
        if baseline.get("status")=="COMPLETED":break
        time.sleep(.1)
    baseline_elapsed=time.monotonic()-baseline_start
    if baseline.get("status")!="COMPLETED":raise AssertionError("baseline did not complete")
    request("/api/control",{"action":"reset"})
    for _ in range(16):
        conn=http.client.HTTPConnection(host[0],int(host[1]),timeout=20)
        conn.request("GET","/api/stream")
        response=conn.getresponse()
        if response.status != 200:raise AssertionError(f"stream status {response.status}")
        connections.append((conn,response))
    extra=http.client.HTTPConnection(host[0],int(host[1]),timeout=20)
    extra.request("GET","/api/stream")
    status=extra.getresponse().status
    extra.close()
    if status != 429:raise AssertionError(f"17th stream status {status}")
    start=time.monotonic()
    request("/api/run",config)
    state={}
    for _ in range(300):
        state=request("/api/state")
        if state.get("status")=="COMPLETED":break
        time.sleep(.1)
    if state.get("status")!="COMPLETED" or state["snapshot"]["step"]!=100:
        raise AssertionError(f"simulation did not complete: {state.get('status')}")
    for key in ("cash", "inventory", "equity", "fees", "fills"):
        if state["snapshot"][key] != baseline["snapshot"][key]:
            raise AssertionError(f"financial output changed under streaming: {key}")
    result=dict(concurrentUnreadStreams=16,overflowStatus=status,completedSteps=100,
                elapsedSeconds=time.monotonic()-start,baselineElapsedSeconds=baseline_elapsed,
                financialOutputsMatch=True,errors=[])
    Path("results/phase2/completion/stream-backpressure.json").write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps(result))
finally:
    for conn,_ in connections:conn.close()
