#!/usr/bin/env python3
"""Verify quote corpus provenance, quality invariants, SHA256SUMS, and runtime bundle parity."""
import datetime as dt
import hashlib
import json
import re
from pathlib import Path
from build_quotes import (
    ROOT,
    PATTERNS,
    HEBREW_ACROSTIC_RE,
    PSALM_RESIDUAL_SUPERSCRIPTION_RE,
    ROMAN_HEADER_RE,
    OCR_GARBLE_RE,
    EMERSON_EDITORIAL_RE,
    start,
    theme,
    candidates,
    key,
    has_unbalanced_quotes,
    slim_record,
)

# 1. Verify vendored source checksums
sums_path = ROOT / 'shared/sources/SHA256SUMS'
assert sums_path.exists(), 'Missing shared/sources/SHA256SUMS'
checked_sources = 0
for line in sums_path.read_text().splitlines():
    line = line.strip()
    if not line:
        continue
    expected_hash, filename = line.split(None, 1)
    src_file = ROOT / 'shared/sources' / filename.strip()
    assert src_file.exists(), f'Missing vendored source {filename}'
    actual_hash = hashlib.sha256(src_file.read_bytes()).hexdigest()
    assert actual_hash == expected_hash, f'SHA256 mismatch for {filename}: {actual_hash} != {expected_hash}'
    checked_sources += 1
assert checked_sources >= 3, 'Expected at least 3 vendored sources in SHA256SUMS'

# 2. Verify canonical shared/quotes.json
canonical_payload = json.loads((ROOT / 'shared/quotes.json').read_text())
days = canonical_payload['days']
seen = set()
ids = set()
pool = {q['id']: q for q in candidates()}

cursor = start(2026)
count = 0
while cursor < start(2036):
    iso = cursor.isoformat()
    q = days[iso]
    assert q == pool[q['id']], f'Source mismatch at {iso}'
    text = q['text']
    assert not has_unbalanced_quotes(text), f'Unbalanced quotes at {iso}: {text}'
    assert not HEBREW_ACROSTIC_RE.match(text), f'Hebrew header at {iso}: {text}'
    assert not ROMAN_HEADER_RE.match(text), f'Roman header at {iso}: {text}'
    if q['sourceId'] == 'kjv':
        assert not PSALM_RESIDUAL_SUPERSCRIPTION_RE.match(text), f'Psalm superscription at {iso}: {text}'
    else:
        assert not OCR_GARBLE_RE.search(text), f'OCR garble at {iso}: {text}'
        assert all(ord(c) <= 127 for c in text), f'Non-ASCII in {q["sourceId"]} at {iso}: {text}'
        if q['sourceId'] == 'emerson':
            assert not EMERSON_EDITORIAL_RE.search(text), f'Emerson editorial note at {iso}: {text}'

    k = key(text)
    assert k not in seen, f'Repeat at {iso}'
    assert q['id'] not in ids, f'Duplicate ID at {iso}'
    seen.add(k)
    ids.add(q['id'])
    t = theme(cursor)
    if t:
        assert re.search(PATTERNS[t], text, re.I), f'Theme mismatch ({t}) at {iso}'
    cursor += dt.timedelta(days=1)
    count += 1

assert count == len(days) == 3653, f'Expected 3653 dates, got {count}/{len(days)}'
assert canonical_payload['firstDate'] == '2025-12-26'
assert canonical_payload['lastDate'] == '2035-12-26'

# 3. Verify slim Android asset matches canonical collection (with only text/author/source)
asset_payload = json.loads((ROOT / 'app/src/main/assets/quotes.json').read_text())
asset_days = asset_payload['days']
assert asset_payload['firstDate'] == canonical_payload['firstDate']
assert asset_payload['lastDate'] == canonical_payload['lastDate']
assert len(asset_days) == 3653
for iso, q in days.items():
    slim = asset_days[iso]
    assert set(slim.keys()) == {'text', 'author', 'source'}, f'Unexpected keys in slim asset at {iso}: {slim.keys()}'
    assert slim == slim_record(q), f'Slim asset mismatch at {iso}'

# 4. Verify shared/Quotes.js matches slim Android asset
js_text = (ROOT / 'shared/Quotes.js').read_text()
m = re.search(r'^var days = (\{.*\});$', js_text, re.M)
assert m, 'Could not parse var days = {...}; from shared/Quotes.js'
js_days = json.loads(m.group(1))
assert js_days == asset_days, 'shared/Quotes.js does not match app/src/main/assets/quotes.json'

canonical_kb = (ROOT / 'shared/quotes.json').stat().st_size / 1024
slim_kb = (ROOT / 'app/src/main/assets/quotes.json').stat().st_size / 1024
js_kb = (ROOT / 'shared/Quotes.js').stat().st_size / 1024
print(
    f'PASS: {count} dates verified; {checked_sources} source SHA256SUMS ok; '
    f'zero OCR/quote/header/footnote defects; '
    f'canonical={canonical_kb:.1f} KiB, slim asset={slim_kb:.1f} KiB, Quotes.js={js_kb:.1f} KiB.'
)
