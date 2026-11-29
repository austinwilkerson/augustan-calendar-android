#!/usr/bin/env python3
"""Build immutable, non-cycling civil-date assignments from public-domain source texts.
Sources are vendored for reproducibility. Editorial extraction rules are explicit below.
Existing assignments are retained: extending END_YEAR cannot move an earlier quote.
"""
import datetime as dt
import hashlib
import json
import re
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
START_YEAR, END_YEAR = 2026, 2035

def start(year):
    import calendar
    return dt.date(year-1,12,27 if calendar.isleap(year) else 26)

def key(text):
    return re.sub(r'[^a-z0-9]', '', text.lower())

def candidates():
    result=[]
    bible=json.loads((ROOT/'shared/sources/kjv.json').read_text())
    # Wisdom, prayer, teaching and letters; omit genealogical/historical narratives.
    books={'Psalms','Proverbs','Ecclesiastes','Romans',
           'I Corinthians','II Corinthians','Galatians','Ephesians','Philippians','Colossians',
           'I Thessalonians','II Thessalonians','I Timothy','II Timothy','Titus','Philemon',
           'Hebrews','James','I Peter','II Peter','I John','II John','III John','Jude'}
    for book in bible['books']:
        if book['name'] not in books: continue
        for chapter in book['chapters']:
            for verse in chapter['verses']:
                text=verse['text'].strip()
                if not 55<=len(text)<=260 or not re.search(r'[.!?]$',text): continue
                if re.search(r'\b(kill|slay|slain|blood|death|dead|hell|damnation|wrath|curse|wicked|adultery|harlot|whore|fornication|circumcision|sword|destroy|enemy|enemies|punish|smite|smitten|fool|fools|servant|slave|women|wife|wives)\b',text,re.I): continue
                ref=f"{book['name']} {chapter['chapter']}:{verse['verse']}"
                result.append(dict(text=text,author=book['name'],source=ref+' (KJV)',sourceId='kjv',locator=ref))
    for filename,author,title,lo,hi in [('meditations.txt','Marcus Aurelius','Meditations, trans. Meric Casaubon',578,5720),('emerson.txt','Ralph Waldo Emerson','Essays',547,6770)]:
        lines=(ROOT/'shared/sources'/filename).read_text().splitlines()
        # Sentence boundaries use source paragraphs; keep full sentences only.
        body='\n'.join(lines[lo-1:hi])
        for paragraph in re.split(r'\n\s*\n',body):
            p=re.sub(r'\s+',' ',paragraph).strip()
            p=re.sub(r'^\d*\.?\s*[IVXLCDM]+\.\s*','',p)
            if '[' in p or '_' in p or 'CHAPTER' in p or 'BOOK' in p: continue
            for sentence in re.split(r'(?<=[.!?])\s+(?=[A-Z])',p):
                if not 55<=len(sentence)<=260: continue
                if not re.match(r'^[A-Z]',sentence) or not re.search(r'[.!?]$',sentence): continue
                if any(c in sentence for c in ['"','“','”']): continue
                if re.search(r'\b(negro|savage|slave|slavery|inferior|suicide|kill|death|dead|blood|women|woman|wife|wives)\b',sentence,re.I): continue
                # Exact normalized sentence must be present in the source paragraph.
                result.append(dict(text=sentence,author=author,source=title,sourceId=filename.split('.')[0],locator='sentence: '+sentence[:72]))
    result=[q for q in result if not re.match(r'^(These|Those|Thus|Such|Then|And he |And they |And when |He said|They said|The hireling|Verily, verily)',q['text'],re.I)]
    unique={}
    for q in result:
        normalized=key(q['text'])
        if normalized not in unique:
            q['id']=hashlib.sha256(normalized.encode()).hexdigest()[:20]
            unique[normalized]=q
    return sorted(unique.values(),key=lambda q:q['id'])

PATTERNS={
'Spirit':r'\b(God|Lord|faith|pray|prayer|spirit|heaven|holy|worship|grace|Christ|Jesus|righteous|righteousness)\b',
'Soul':r'\b(love|charity|kind|kindness|friend|friends|friendship|heart|joy|peace|gentle|goodness|mercy|merciful|forgive|forgiving|compassion|neighbour|neighbor|patience|patient|glad|happy|happiness|soul)\b',
'Mind':r'\b(mind|think|thought|thoughts|learn|learning|understand|understanding|wisdom|wise|knowledge|reason|truth|study|read|reading|book|books|judgment|know|understood|intellect|intellectual|scholar|science|education|philosophy|consider|perceive|sense|nature)\b',
'Body':r'\b(body|bodies|health|healthy|strength|strong|work|works|working|labor|labour|diligent|diligence|rest|sleep|walk|run|race|bread|eat|food|drink|life|live|living|exercise|hand|hands|foot|feet|flesh|power|action|act|practice|habit|habits|temperance|temperate|endure|endurance|do|doing)\b'
}

def theme(date):
    year=date.year+(date>=start(date.year+1))
    offset=(date-start(year)).days
    month,day=divmod(offset,40)
    return (['Spirit','Soul','Mind','Body','',''][day] if month==9 else {0:'Spirit',4:'Soul',5:'Mind',9:'Body'}.get(day%10,''))

def build():
    pool=candidates()
    print('Candidates:',len(pool))
    for t,p in PATTERNS.items(): print(t,sum(bool(re.search(p,q['text'],re.I)) for q in pool))
    output=ROOT/'shared/quotes.json'
    old=json.loads(output.read_text())['days'] if output.exists() else {}
    used={key(q['text']) for q in old.values()}
    days={}; cursor=start(START_YEAR)
    while cursor<start(END_YEAR+1):
        days[cursor.isoformat()]=old.get(cursor.isoformat())
        cursor+=dt.timedelta(days=1)
    # Allocate themed days before ordinary days, preserving thematic supply.
    pending=[dt.date.fromisoformat(d) for d,q in days.items() if q is None]
    groups=sorted(PATTERNS,key=lambda t:sum(bool(re.search(PATTERNS[t],q['text'],re.I)) for q in pool))+['']
    for group in groups:
        options=[q for q in pool if not group or re.search(PATTERNS[group],q['text'],re.I)]
        for date in pending:
            if theme(date)!=group: continue
            while options and key(options[-1]['text']) in used: options.pop()
            q=options.pop() if options else None
            if q is None: raise RuntimeError(f'Not enough unique quotes for {group}: {date}')
            used.add(key(q['text'])); days[date.isoformat()]=q
    assert all(days.values())
    payload={'schemaVersion':1,'firstDate':min(days),'lastDate':max(days),'days':days}
    output.write_text(json.dumps(payload,ensure_ascii=False,separators=(',',':'))+'\n')
    (ROOT/'app/src/main/assets/quotes.json').write_bytes(output.read_bytes())
    js='// Generated from shared/quotes.json. Do not edit assignments by hand.\nvar days = '+json.dumps(days,ensure_ascii=False,separators=(',',':'))+';\n'
    js+='''function forDay(year,month,day,theme) {
    function leap(y) { return y%4===0 && (y%100!==0 || y%400===0); }
    var date=new Date(Date.UTC(year-1,11,leap(year)?27:26)+ (month*40+day-1)*86400000);
    var key=date.getUTCFullYear()+'-'+('0'+(date.getUTCMonth()+1)).slice(-2)+'-'+('0'+date.getUTCDate()).slice(-2);
    return days[key] || null;
}
'''
    (ROOT/'shared/Quotes.js').write_text(js)
    print(f'{len(days)} unique daily quotes: {min(days)} through {max(days)}')
if __name__=='__main__': build()
