#!/usr/bin/env python3
"""Executable system tests against an already running local API; no third-party packages."""
import json,os,time,urllib.request,urllib.error
BASE=os.environ.get("AMME_API","http://127.0.0.1:8080")
def call(path,data=None):
    request=urllib.request.Request(BASE+path,data=None if data is None else json.dumps(data).encode(),headers={"Content-Type":"application/json"})
    with urllib.request.urlopen(request,timeout=30) as r:return json.load(r)
assert call("/api/health")["mode"]=="synthetic-simulation"
c=json.load(open("configs/sample.json"));c["steps"]=100
call("/api/run",c)
for _ in range(200):
    s=call("/api/state")
    if s["status"] in ("COMPLETED","ERROR"):break
    time.sleep(.05)
assert s["status"]=="COMPLETED",s
assert s["snapshot"]["step"]==100,s["snapshot"]["step"]
assert s["snapshot"]["cash"]>=0 and s["snapshot"]["inventory"]>=0
summary=s["summary"]
call("/api/control",{"action":"replay"})
for _ in range(200):
    s=call("/api/state")
    if s["status"]=="COMPLETED":break
    time.sleep(.05)
assert s["summary"]==summary,"Replay summaries differ"
with urllib.request.urlopen(BASE+"/api/stream",timeout=5) as r:
    lines=[r.readline().decode() for _ in range(3)]
    assert any("event:state" in x for x in lines),lines
assert len(call("/api/compare",c)["results"])==5
try:call("/api/control",{"action":"bad"})
except urllib.error.HTTPError as e:assert e.code==400
else:raise AssertionError("Invalid action accepted")
print("PASS: health, engine-to-API flow, cash/inventory, replay, SSE, five-strategy comparison, invalid control")
