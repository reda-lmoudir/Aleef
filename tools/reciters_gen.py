# Generate assets/reciters.js: official quran.com reciters with ayah timings.
# Source: https://api.quran.com/api/v4/chapter_recitations/{id}/{chapter}?segments=true
# (audio_url + timestamps[].timestamp_from in ms). Alaa Aqel is not in their
# catalog (checked resources/recitations), so he keeps our generated timings
# in ayah-times.js and is listed first with base=null.
import json, urllib.request, concurrent.futures, re, sys

RECITERS = [
    (7,  'afasy',     'مشاري راشد العفاسي'),
    (3,  'sudais',    'عبد الرحمن السديس'),
    (6,  'husary',    'محمود خليل الحصري'),
    (9,  'minshawi',  'محمد صديق المنشاوي'),
    (2,  'abdulbaset','عبد الباسط عبد الصمد'),
    (10, 'shuraym',   'سعود الشريم'),
    (4,  'shatri',    'أبو بكر الشاطري'),
    (5,  'hani',      'هاني الرفاعي'),
]
AYAT=[7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]

def fetch(args):
    rid, ch = args
    url = f'https://api.quran.com/api/v4/chapter_recitations/{rid}/{ch}?segments=true'
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={'User-Agent':'Mozilla/5.0'})
            with urllib.request.urlopen(req, timeout=30) as r:
                return rid, ch, json.load(r)['audio_file']
        except Exception as e:
            if attempt == 2: raise
    raise RuntimeError(url)

out = [{'id':'alaa','name':'علاء عقل','base':None}]
for rid, slug, name in RECITERS:
    with concurrent.futures.ThreadPoolExecutor(8) as ex:
        results = dict()
        for _, ch, af in ex.map(fetch, [(rid, ch) for ch in range(1, 115)]):
            results[ch] = af
    bases = set(); pads = set()
    times = {}
    for ch in range(1, 115):
        af = results[ch]
        m = re.match(r'^(.*/)(\d+)\.mp3$', af['audio_url'])
        assert m, af['audio_url']
        bases.add(m.group(1)); pads.add(len(m.group(2))==3)
        ts = af.get('timestamps') or []
        assert len(ts) == AYAT[ch-1], (slug, ch, len(ts), AYAT[ch-1])
        starts = [round(t['timestamp_from']/1000, 2) for t in ts]
        assert starts == sorted(starts), (slug, ch)
        times[str(ch)] = starts
    assert len(bases) == 1, (slug, bases)
    base = bases.pop()
    print(slug, base, 'chapters ok')
    entry={'id':slug,'name':name,'base':base,'times':times}
    if pads=={True}: entry['pad']=1
    out.append(entry)

with open('assets/reciters.js','w') as f:
    f.write('const RECITERS=' + json.dumps(out, ensure_ascii=False, separators=(',',':')) + ';\n')
print('reciters', len(out))
