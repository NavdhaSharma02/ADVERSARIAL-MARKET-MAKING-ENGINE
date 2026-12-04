#!/usr/bin/env python3
"""Publish compact dashboard evidence from completed experiment artifacts."""
import json
from pathlib import Path
from run_phase2 import grouped, metric, percentile, read_rows

root = Path('results/phase2/continuation')
stages = []
for name, folder in [(name, root / name) for name in ('screening', 'validation', 'final', 'ablations')] + [
        ('defense-ablation', root.parent / 'completion' / 'ablations'),
        ('competitor-latency', root.parent / 'completion' / 'competitor-latency')]:
    aggregate = folder / 'aggregate.json'
    raw = folder / 'runs.jsonl'
    if not aggregate.exists() or not raw.exists():
        continue
    data = json.loads(aggregate.read_text())
    data['name'] = name
    data['distributions'] = {
        label: [percentile([metric(row, 'netPnl2') for row in group], p)
                for p in (.05, .25, .5, .75, .95)]
        for label, group in grouped(read_rows(raw)).items()
    }
    stages.append(data)
decision_path = root / 'final/decision.json'
if not decision_path.exists():
    decision_path = root / 'validation/selection-decision.json'
if not decision_path.exists():
    decision_path = root / 'decision.json'
decision = json.loads(decision_path.read_text()) if decision_path.exists() else None
systems = root / 'systems/aggregate.json'
publication = {'stages': stages, 'decision': json.dumps(decision) if decision else
               'Screening is complete. Validation and promotion remain pending.'}
if systems.exists():
    publication['systems'] = json.loads(systems.read_text())
estimator = root.parent / 'completion' / 'estimator-diagnostics.json'
if estimator.exists():
    publication['estimatorDiagnostics'] = json.loads(estimator.read_text())
(root / 'publication.json').write_text(json.dumps(publication, indent=2) + '\n')
