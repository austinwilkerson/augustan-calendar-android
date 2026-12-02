#!/usr/bin/env python3
"""Build immutable, non-cycling civil-date assignments from public-domain source texts.
Sources are vendored for reproducibility. Editorial extraction rules are explicit below.
Existing valid assignments are retained: extending END_YEAR cannot move an earlier quote.
"""
import datetime as dt
import hashlib
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
START_YEAR, END_YEAR = 2026, 2035

HEBREW_ACROSTIC_RE = re.compile(r'^[\u0590-\u05ff]\s+[A-Z]+\.\s*')
PSALM_SUPERSCRIPTION_RE = re.compile(
    r'^(?:'
    r'To the chief Musician[^.]*\.\s*|'
    r'(?:A\s+)?(?:Psalm|Song|Maschil|Michtam|Shiggaion|Prayer)'
    r'(?:\s+(?:and|or)\s+(?:Psalm|Song))?'
    r'(?:\s+(?:of|for|upon|to|in|at|on)\b[^.]*)?\.\s*|'
    r'David[’\']s\s+Psalm[^.]*\.\s*'
    r')',
    re.I,
)
PSALM_RESIDUAL_SUPERSCRIPTION_RE = re.compile(
    r'^(?:To the chief Musician|(?:A\s+)?(?:Psalm|Song|Maschil|Michtam|Shiggaion|Prayer)\b|David[’\']s\s+Psalm)',
    re.I,
)
ROMAN_HEADER_RE = re.compile(r'^(?:\d*\.?\s*[IVXLCDM]+\.\s+|(?:[IVXLCDM]{2,}|[VXLCDM])\.?\s+|\d+\.\s+)')
OCR_GARBLE_RE = re.compile(r'[~&{}<>\\^|*@#%+=]|[A-Za-z]\d|\d[A-Za-z]')
EMERSON_EDITORIAL_RE = re.compile(
    r"(?:delivered at Cambridge|Phi Beta Kappa|first twenty-five men|Transcriber's Note|Harvard Chapter|graduating class)",
    re.I,
)


def start(year):
    import calendar
    return dt.date(year - 1, 12, 27 if calendar.isleap(year) else 26)


def key(text):
    return re.sub(r'[^a-z0-9]', '', text.lower())


def has_unbalanced_quotes(text):
    if any(c in text for c in ('"', '“', '”', '‘')):
        return True
    # Remove word-internal apostrophes (e.g., one's, don't, o'er) and plural possessives (e.g., friends')
    stripped = re.sub(r"(?<=[A-Za-z])['’](?=[A-Za-z])", '', text)
    stripped = re.sub(r"(?<=s)['’](?=\s|$|[.,;:!?])", '', stripped)
    # Any remaining ASCII single quote or curly apostrophe indicates a quotation mark.
    quotes = re.findall(r"['’]", stripped)
    if not quotes:
        return False
    # Reject any remaining quotation mark if count is odd or if quotes are improperly nested.
    depth = 0
    for m in re.finditer(r"['’]", stripped):
        pos = m.start()
        prev_ch = stripped[pos - 1] if pos > 0 else ' '
        next_ch = stripped[pos + 1] if pos + 1 < len(stripped) else ' '
        is_open = prev_ch in ' ([{:-—' and next_ch not in ' .,;:!?)]}'
        is_close = not is_open
        if is_open:
            depth += 1
        elif is_close:
            depth -= 1
            if depth < 0:
                return True
    return depth != 0


def split_sentences(paragraph):
    """Split paragraph into sentences without breaking inside open single-quoted spans."""
    sentences = []
    buf = []
    in_quote = False
    i = 0
    n = len(paragraph)
    while i < n:
        ch = paragraph[i]
        buf.append(ch)
        if ch == "'":
            prev_ch = paragraph[i - 1] if i > 0 else ' '
            next_ch = paragraph[i + 1] if i + 1 < n else ' '
            # Ignore word-internal apostrophes and plural possessives
            if not (prev_ch.isalpha() and next_ch.isalpha()) and not (prev_ch == 's' and next_ch in ' .,;:!?'):
                if not in_quote and prev_ch in ' ([{:-' and next_ch not in ' .,;:!?':
                    in_quote = True
                elif in_quote:
                    in_quote = False
        if not in_quote and ch in '.!?':
            # Check if followed by whitespace + uppercase start of next sentence
            j = i + 1
            while j < n and paragraph[j] == "'":
                buf.append(paragraph[j])
                j += 1
            k = j
            while k < n and paragraph[k].isspace():
                k += 1
            if k > j and k < n and paragraph[k].isupper():
                sentences.append(''.join(buf).strip())
                buf = []
                i = k
                continue
            i = j
            continue
        i += 1
    if buf:
        tail = ''.join(buf).strip()
        if tail:
            sentences.append(tail)
    return sentences


def is_clean_text(text, source_id):
    if not 55 <= len(text) <= 260:
        return False
    if not re.match(r'^[A-Z]', text) or not re.search(r'[.!?]$', text):
        return False
    if has_unbalanced_quotes(text):
        return False
    if HEBREW_ACROSTIC_RE.match(text):
        return False
    if ROMAN_HEADER_RE.match(text):
        return False
    if source_id == 'kjv':
        if PSALM_RESIDUAL_SUPERSCRIPTION_RE.match(text):
            return False
    else:
        if any(ord(c) > 127 for c in text):
            return False
        if OCR_GARBLE_RE.search(text):
            return False
        if source_id == 'emerson' and EMERSON_EDITORIAL_RE.search(text):
            return False
    return True


def candidates():
    result = []
    bible = json.loads((ROOT / 'shared/sources/kjv.json').read_text())
    # Wisdom, prayer, teaching and letters; omit genealogical/historical narratives.
    books = {
        'Psalms', 'Proverbs', 'Ecclesiastes', 'Romans',
        'I Corinthians', 'II Corinthians', 'Galatians', 'Ephesians', 'Philippians', 'Colossians',
        'I Thessalonians', 'II Thessalonians', 'I Timothy', 'II Timothy', 'Titus', 'Philemon',
        'Hebrews', 'James', 'I Peter', 'II Peter', 'I John', 'II John', 'III John', 'Jude',
    }
    for book in bible['books']:
        if book['name'] not in books:
            continue
        for chapter in book['chapters']:
            for verse in chapter['verses']:
                text = verse['text'].strip()
                if book['name'] == 'Psalms':
                    text = HEBREW_ACROSTIC_RE.sub('', text)
                    if verse['verse'] == 1:
                        text = PSALM_SUPERSCRIPTION_RE.sub('', text).strip()
                if not is_clean_text(text, 'kjv'):
                    continue
                if re.search(
                    r'\b(kill|slay|slain|blood|death|dead|hell|damnation|wrath|curse|wicked|adultery|harlot|whore|fornication|circumcision|sword|destroy|enemy|enemies|punish|smite|smitten|fool|fools|servant|slave|women|wife|wives)\b',
                    text,
                    re.I,
                ):
                    continue
                ref = f"{book['name']} {chapter['chapter']}:{verse['verse']}"
                result.append(dict(text=text, author=book['name'], source=ref + ' (KJV)', sourceId='kjv', locator=ref))

    for filename, author, title, lo, hi in [
        ('meditations.txt', 'Marcus Aurelius', 'Meditations, trans. Meric Casaubon', 578, 5720),
        ('emerson.txt', 'Ralph Waldo Emerson', 'Essays', 559, 6770),
    ]:
        source_id = filename.split('.')[0]
        lines = (ROOT / 'shared/sources' / filename).read_text().splitlines()
        body = '\n'.join(lines[lo - 1:hi])
        for paragraph in re.split(r'\n\s*\n', body):
            if source_id == 'emerson' and paragraph.startswith('     '):
                continue
            p = re.sub(r'\s+', ' ', paragraph).strip()
            p = ROMAN_HEADER_RE.sub('', p)
            if '[' in p or ']' in p or '_' in p or 'CHAPTER' in p or 'BOOK' in p:
                continue
            if source_id == 'emerson' and EMERSON_EDITORIAL_RE.search(p):
                continue
            for sentence in split_sentences(p):
                sentence = ROMAN_HEADER_RE.sub('', sentence).strip()
                if not is_clean_text(sentence, source_id):
                    continue
                if re.search(
                    r'\b(negro|savage|slave|slavery|inferior|suicide|kill|death|dead|blood|women|woman|wife|wives)\b',
                    sentence,
                    re.I,
                ):
                    continue
                result.append(
                    dict(
                        text=sentence,
                        author=author,
                        source=title,
                        sourceId=source_id,
                        locator='sentence: ' + sentence[:72],
                    )
                )

    result = [
        q for q in result
        if not re.match(
            r'^(These|Those|Thus|Such|Then|And he |And they |And when |He said|They said|The hireling|Verily, verily|Out of )',
            q['text'],
            re.I,
        )
    ]
    unique = {}
    for q in result:
        normalized = key(q['text'])
        if normalized not in unique:
            q['id'] = hashlib.sha256(normalized.encode()).hexdigest()[:20]
            unique[normalized] = q
    return sorted(unique.values(), key=lambda q: q['id'])


PATTERNS = {
    'Spirit': r'\b(God|Lord|faith|pray|prayer|spirit|heaven|holy|worship|grace|Christ|Jesus|righteous|righteousness)\b',
    'Soul': r'\b(love|charity|kind|kindness|friend|friends|friendship|heart|joy|peace|gentle|goodness|mercy|merciful|forgive|forgiving|compassion|neighbour|neighbor|patience|patient|glad|happy|happiness|soul)\b',
    'Mind': r'\b(mind|think|thought|thoughts|learn|learning|understand|understanding|wisdom|wise|knowledge|reason|truth|study|read|reading|book|books|judgment|know|understood|intellect|intellectual|scholar|science|education|philosophy|consider|perceive|sense|nature)\b',
    'Body': r'\b(body|bodies|health|healthy|strength|strong|work|works|working|labor|labour|diligent|diligence|rest|sleep|walk|run|race|bread|eat|food|drink|life|live|living|exercise|hand|hands|foot|feet|flesh|power|action|act|practice|habit|habits|temperance|temperate|endure|endurance|do|doing)\b',
}


def theme(date):
    year = date.year + (date >= start(date.year + 1))
    offset = (date - start(year)).days
    month, day = divmod(offset, 40)
    return (
        ['Spirit', 'Soul', 'Mind', 'Body', '', ''][day]
        if month == 9
        else {0: 'Spirit', 4: 'Soul', 5: 'Mind', 9: 'Body'}.get(day % 10, '')
    )


def slim_record(q):
    return {'text': q['text'], 'author': q['author'], 'source': q['source']}


def build():
    pool = candidates()
    pool_by_id = {q['id']: q for q in pool}
    print('Candidates:', len(pool))
    for t, p in PATTERNS.items():
        print(t, sum(bool(re.search(p, q['text'], re.I)) for q in pool))

    output = ROOT / 'shared/quotes.json'
    old = json.loads(output.read_text())['days'] if output.exists() else {}
    days = {}
    used = set()
    kept = 0
    replaced = 0
    cursor = start(START_YEAR)
    while cursor < start(END_YEAR + 1):
        iso = cursor.isoformat()
        existing = old.get(iso)
        t = theme(cursor)
        if (
            existing is not None
            and existing.get('id') in pool_by_id
            and existing == pool_by_id[existing['id']]
            and (not t or re.search(PATTERNS[t], existing['text'], re.I))
            and key(existing['text']) not in used
        ):
            days[iso] = existing
            used.add(key(existing['text']))
            kept += 1
        else:
            days[iso] = None
            if existing is not None:
                replaced += 1
        cursor += dt.timedelta(days=1)

    # Allocate themed days before ordinary days, preserving thematic supply.
    pending = [dt.date.fromisoformat(d) for d, q in days.items() if q is None]
    groups = sorted(PATTERNS, key=lambda t: sum(bool(re.search(PATTERNS[t], q['text'], re.I)) for q in pool)) + ['']
    for group in groups:
        options = [q for q in pool if not group or re.search(PATTERNS[group], q['text'], re.I)]
        for date in pending:
            if theme(date) != group:
                continue
            while options and key(options[-1]['text']) in used:
                options.pop()
            q = options.pop() if options else None
            if q is None:
                raise RuntimeError(f'Not enough unique quotes for {group}: {date}')
            used.add(key(q['text']))
            days[date.isoformat()] = q

    assert all(days.values())
    canonical = {'schemaVersion': 1, 'firstDate': min(days), 'lastDate': max(days), 'days': days}
    output.write_text(json.dumps(canonical, ensure_ascii=False, separators=(',', ':')) + '\n')

    slim_days = {iso: slim_record(q) for iso, q in days.items()}
    slim_payload = {'schemaVersion': 1, 'firstDate': min(days), 'lastDate': max(days), 'days': slim_days}
    (ROOT / 'app/src/main/assets/quotes.json').write_text(
        json.dumps(slim_payload, ensure_ascii=False, separators=(',', ':')) + '\n'
    )

    js = (
        '// Generated from shared/quotes.json. Do not edit assignments by hand.\n'
        'var days = ' + json.dumps(slim_days, ensure_ascii=False, separators=(',', ':')) + ';\n'
        'function forDay(year,month,day,theme) {\n'
        '    function leap(y) { return y%4===0 && (y%100!==0 || y%400===0); }\n'
        '    var date=new Date(Date.UTC(year-1,11,leap(year)?27:26)+(month*40+day-1)*86400000);\n'
        '    var key=date.getUTCFullYear()+"-"+("0"+(date.getUTCMonth()+1)).slice(-2)+"-"+("0"+date.getUTCDate()).slice(-2);\n'
        '    return days[key] || null;\n'
        '}\n'
    )
    (ROOT / 'shared/Quotes.js').write_text(js)
    print(f'{len(days)} unique daily quotes: {min(days)} through {max(days)} (kept {kept}, replaced {replaced})')


if __name__ == '__main__':
    build()
