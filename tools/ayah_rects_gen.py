# Generate assets/ayah-rects.js from ayahinfo_1260.db glyph bounds (Quran Android,
# files.quran.app/hafs/madani/databases/ayahinfo/ayahinfo_1260.zip).
# Page images are the official Quran Android Madani pages at width 1260
# (files.quran.app/hafs/madani/width_1260/pageNNN.png, 1260x2038), the very
# images ayahinfo coordinates were made for. Segment = union of the ayah's
# glyph bounds on one line, clipped at the midpoint with neighbouring ayahs
# on the same line (glyph boxes overlap there) and padded vertically only
# within half the gap to the next line, so the highlight covers the full
# text with diacritics and never crosses into a neighbouring ayah (1.22).
# Shared logic and audit notes: tools/rects_common.py.
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from rects_common import build_rects

db = sys.argv[1] if len(sys.argv) > 1 else '/tmp/themes/ayahinfo_1260.db'
out, n, ayahs = build_rects(db, 1260, 2038)
assert ayahs == 6236, ayahs
path = os.path.join(os.path.dirname(__file__), '..', 'assets', 'ayah-rects.js')
with open(path, 'w') as f:
    f.write('const AYAH_RECTS=' + json.dumps(out, separators=(',', ':')) + ';\n')
print('segments', n, 'ayahs', ayahs, path)
