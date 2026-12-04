#!/usr/bin/env python3
"""Independently recheck saved Phase II result identities and paired paths."""
import hashlib
import json
import sys
from pathlib import Path

root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path('results/phase2/continuation')
checks = []
errors = []
for manifest in sorted(root.rglob('manifest.json')):
    if 'superseded-scheduler' in manifest.parts or 'ablations-schema-mismatch' in manifest.parts:
        continue
    info = json.loads(manifest.read_text())
    raw = manifest.parent / 'runs.jsonl'
    if not raw.exists():
        continue
    h = hashlib.sha256()
    count = 0
    paths = {}
    with raw.open('rb') as stream:
        for line in stream:
            h.update(line)
            row = json.loads(line)
            count += 1
            spec, summary = row['spec'], row['summary']
            if not summary['invariantsVerified']:
                errors.append(f'{raw}:{count}: invariant failure')
            for name in ('publicAttribution', 'exogenousAttribution'):
                a = summary[name]
                if (a['markedEquity2'] - a['initialMarkedEquity2'] != a['netPnl2']
                    or a['executionEdge2'] + a['inventoryRevaluation2'] - a['fees2'] != a['netPnl2']
                    or a['fundedInventoryCarry2'] + a['activeInventoryCarry2'] != a['inventoryRevaluation2']
                    or a['netPnl2'] - a['fundedInventoryCarry2'] != a['excessVsFundedHold2']
                    or a['residual2'] != 0):
                    errors.append(f'{raw}:{count}: {name} reconciliation')
            key = (spec['cell'], spec['simulation']['seed'])
            fingerprint = summary['exogenousPathSha256']
            if key in paths and paths[key] != fingerprint:
                errors.append(f'{raw}:{count}: exogenous path mismatch')
            paths[key] = fingerprint
    if count != info['runs'] or h.hexdigest() != info['rawSha256']:
        errors.append(f'{raw}: manifest mismatch')
    checks.append({'artifact': str(raw), 'rows': count, 'pairedPaths': len(paths), 'sha256': h.hexdigest()})
decision_path = root/'validation/selection-decision.json'
if not decision_path.exists():
    decision_path = Path('results/phase2/continuation/validation/selection-decision.json')
decision = json.loads(decision_path.read_text())
final_files = list(root.glob('final/**/runs.jsonl'))
if decision['decision'] == 'RETAIN_CONTROL' and final_files:
    errors.append('final data exists despite retain-control decision')
result = {'artifacts': checks, 'rows': sum(x['rows'] for x in checks), 'errors': errors,
          'validationDecision': decision['decision'], 'finalRawFiles': len(final_files)}
(root/'independent-audit.json').write_text(json.dumps(result, indent=2)+'\n')
print(json.dumps({'artifacts':len(checks),'rows':result['rows'],'errors':len(errors)}))
if errors:
    raise SystemExit(1)
