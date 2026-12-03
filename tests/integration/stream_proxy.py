#!/usr/bin/env python3
"""Regression: a compressed proxied idle stream must not buffer indefinitely."""
import http.client,os
from urllib.parse import urlparse
u=urlparse(os.environ.get("AMME_DASHBOARD","http://127.0.0.1:3000"))
c=http.client.HTTPConnection(u.hostname,u.port,timeout=2)
c.request("GET","/api/stream",headers={"Accept-Encoding":"gzip"})
r=c.getresponse();assert r.status==200
assert r.getheader("Content-Encoding")!="gzip","SSE gzip buffering regressed"
assert r.readline().decode().strip()=="event:state"
c.close();print("PASS: gzip-requesting client receives initial proxy SSE event within two seconds")
