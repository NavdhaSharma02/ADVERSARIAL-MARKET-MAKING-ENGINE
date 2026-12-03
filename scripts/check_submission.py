#!/usr/bin/env python3
from pathlib import Path
import re
p=Path("SUBMISSION.md")
if not p.exists():
    raise SystemExit("SUBMISSION.md is missing")
s=p.read_text(); words=len(s.split())
assert words<=800, f"{words} words exceeds 800"
sections=re.findall(r"^### ([1-8])\. ",s,re.M)
assert sections==list("12345678"),sections
for required in ("Aayush Dwivedi","VIT Vellore","24BCT0058","GitHub Repository Link:","Target Commit Hash:"):
    assert required in s,required
print(f"SUBMISSION: {words}/800 words; all eight sections and header fields present")
