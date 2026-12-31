#!/usr/bin/env python3
import os, json, sys, glob
sys.path.insert(0, 'sync-work')
from sync_gen import surah_timings
import concurrent.futures

BASE = 'sync-work'
ayat = [7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]
os.makedirs(f'{BASE}/timings', exist_ok=True)
surah_files = {}
for f in os.listdir(f'{BASE}/surah'):
    if f.endswith('.mp3'):
        surah_files[int(f[:3])] = f'{BASE}/surah/{f}'

def one(s):
    out = f'{BASE}/timings/{s:03d}.json'
    if os.path.exists(out):
        return s, 'cached'
    ayahs = [f'{BASE}/ayah/{s:03d}{a:03d}.mp3' for a in range(1, ayat[s-1]+1)]
    missing = [a for a in ayahs if not os.path.exists(a)]
    if missing:
        return s, f'MISSING {len(missing)} ayah files'
    starts, scores, total = surah_timings(surah_files[s], ayahs)
    json.dump({'starts': starts, 'scores': scores, 'total': round(total,3)},
              open(out, 'w'))
    return s, f'ok minscore={min(scores)} last={starts[-1]} total={total:.1f}'

if __name__ == '__main__':
    todo = [int(x) for x in sys.argv[1:]] or list(range(1, 115))
    with concurrent.futures.ProcessPoolExecutor(3) as ex:
        for s, msg in ex.map(one, todo):
            print(s, msg, flush=True)
    # assemble
    all_t, bad = {}, []
    for s in range(1, 115):
        p = f'{BASE}/timings/{s:03d}.json'
        if not os.path.exists(p):
            bad.append(s); continue
        d = json.load(open(p))
        all_t[str(s)] = d['starts']
        if min(d['scores']) < 0.85:
            bad.append((s, min(d['scores'])))
    print('assembled', len(all_t), 'bad', bad)
    if len(all_t) == 114:
        js = 'const AYAH_TIMES=' + json.dumps(all_t, separators=(',', ':')) + ';\n'
        open(f'{BASE}/ayah-times.js', 'w').write(js)
        print('ayah-times.js', len(js))
