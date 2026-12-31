# Generate per-theme ayah highlight rects + Qaloon reciters/timings.
# Sources (Quran Android / quran.com official servers, verified 2026-12-30):
#  - Madani:  files.quran.app/hafs/madani/width_1260/pageNNN.png (1260x2038)
#             + ayahinfo_1260 glyphs -> assets/ayah-rects.js (existing generator)
#  - Decorated: motakafi-mushaf.pages.dev/images/hafs/NNN.webp (654x960);
#             y from the detected ink band of each line slot on the actual
#             page, x from ink regression, pages 1-2 medallion transform
#             (see tools/rects_common.py, 1.22 accuracy audit)
#  - Tajweed: files.quran.app/hafs/tajweed/zips/images_1280.zip (1340x1890)
#             + ayahinfo_1280 glyphs (centred, +30 x)
#  - Qaloon:  files.quran.app/qaloon/kingfahd/width_1310/pageNNN.png (1310x2032)
#             + ayahinfo_1310 glyphs (6214 ayahs, Madani counting)
#             + qaloon reciter timing dbs files.quran.app/qaloon/databases/audio/
# Databases are read from /tmp/themes (download the ayahinfo zips there).
import sqlite3, json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from rects_common import build_rects, build_decor_rects

T = '/tmp/themes'
A = os.path.join(os.path.dirname(__file__), '..', 'assets')


def dump(name, var, data):
    with open(os.path.join(A, name), 'w') as f:
        f.write('const ' + var + '=' + json.dumps(data, separators=(',', ':')) + ';\n')
    print(name, os.path.getsize(os.path.join(A, name)))


# Decorated: ink-band line slots per page (downloads page images to cache)
out, n, ay = build_decor_rects(os.path.join(T, 'ayahinfo_1260.db'),
                               cache_dir=os.path.join(T, 'decor'))
assert ay == 6236, ay
dump('ayah-rects-decor.js', 'AYAH_RECTS_DECOR', out); print('decor segments', n)

# Tajweed: page images are 1340x1890, glyph space 1280 wide centred (+30 x)
out, n, ay = build_rects(os.path.join(T, 'ayahinfo_1280.db'), 1340, 1890,
                         transform=(1, 1, 30, 0))
assert ay == 6236, ay
dump('ayah-rects-tajweed.js', 'AYAH_RECTS_TAJWEED', out); print('tajweed segments', n)

# Qaloon: 1310x2032, 6214 ayahs
out, n, ay = build_rects(os.path.join(T, 'ayahinfo_1310.db'), 1310, 2032)
assert ay == 6214, ay
dump('ayah-rects-qaloon.js', 'AYAH_RECTS_QALOON', out); print('qaloon segments', n)

# Qaloon surah start pages from glyph data (first page each surah appears)
c = sqlite3.connect(os.path.join(T, 'ayahinfo_1310.db'))
sp = [c.execute("select min(page_number) from glyphs where sura_number=?", (s,)).fetchone()[0]
      for s in range(1, 115)]
print('qaloon surahPage', sp)

# Qaloon reciters with official timings (skipped if timing dbs not present,
# so rect regeneration never clobbers the shipped qaloon.js)
recs = [
    ('husary_qaloon', 'محمود خليل الحصري (قالون)',
     'https://mirrors.quranicaudio.com/elhusary/qaloon/husary_qaloon/', 'husary_qaloon.db'),
    ('attarabolsi', 'أحمد خضر الطرابلسي (قالون)',
     'https://mirrors.quranicaudio.com/tvquran/ahmad_khidr_attarabolsi_qaloon/', 'attarabolsi.db'),
    ('hudhayfi_qaloon', 'علي الحذيفي (قالون)',
     'https://mirrors.quranicaudio.com/qurancomplex/ali_hudhayfi_qaloon/', 'hudhayfi_qaloon.db'),
]
if all(os.path.exists(os.path.join(T, db)) for _, _, _, db in recs):
    qal = []
    for rid, name, base, db in recs:
        c = sqlite3.connect(os.path.join(T, db))
        times = {}
        for sura, ayah, t in c.execute("select sura,ayah,time from timings where ayah!=999 order by sura,ayah"):
            times.setdefault(str(sura), []).append(round(t / 1000, 2))
        assert len(times) == 114
        total = sum(len(v) for v in times.values())
        print(rid, 'timed ayahs', total)
        qal.append({'id': rid, 'name': name, 'base': base, 'pad': 1, 'times': times})
    dump('qaloon.js', 'QALOON_DATA', {'surahPage': sp, 'reciters': qal})
else:
    print('qaloon timing dbs not in', T, '- qaloon.js left unchanged')
