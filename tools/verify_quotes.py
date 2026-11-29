#!/usr/bin/env python3
import datetime as dt
import hashlib
import json
import re
from pathlib import Path
from build_quotes import ROOT, start, theme, PATTERNS, candidates, key
payload=json.loads((ROOT/'shared/quotes.json').read_text())
days=payload['days']; seen=set(); ids=set()
pool={q['id']:q for q in candidates()}
cursor=start(2026); count=0
while cursor<start(2036):
    q=days[cursor.isoformat()]
    assert q==pool[q['id']], f'Source mismatch at {cursor}'
    k=key(q['text']); assert k not in seen, f'Repeat at {cursor}'
    assert q['id'] not in ids
    seen.add(k); ids.add(q['id'])
    t=theme(cursor)
    if t: assert re.search(PATTERNS[t],q['text'],re.I), f'Theme mismatch at {cursor}'
    cursor+=dt.timedelta(days=1);count+=1
assert count==len(days)==3653
assert (ROOT/'shared/quotes.json').read_bytes()==(ROOT/'app/src/main/assets/quotes.json').read_bytes()
print(f'PASS: {count} dates; no duplicate normalized texts or IDs; source and theme checks; Android asset matches canonical collection.')
