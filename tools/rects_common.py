# Shared ayah-highlight rect generation (1.22 accuracy audit).
#
# Root causes fixed here (found by auditing all 13,766 segments per theme
# against the official ayahinfo glyph bounds, 2026-12-30):
#  * Glyph (word) boxes of neighbouring ayahs on the same line overlap by
#    up to ~1% of page width (4,724 overlapping pairs in Madani), so a plain
#    union + pad highlight visibly extends past the ayah marker into the
#    next ayah. Segments are now clipped at the midpoint between adjacent
#    segments on the same line, and horizontal pad is limited to half the
#    real gap.
#  * A 3% vertical inset clipped diacritics; rects now use the full glyph
#    y-union plus a small pad clipped at half the gap to the next line, so
#    the band covers upper/lower diacritics without touching the next line.
#  * The decorated (motakafi) theme used one linear transform for all pages
#    plus a 31% vertical expansion: bands overlapped adjacent lines
#    (7,578 vertical-overlap pairs), drifted after surah-title bands, and
#    pages 1-2 (ornamented medallion) were highlighted far above the text.
#    Decor y now comes from the detected ink band of each of the 15 line
#    slots on the actual page image (grid model + per-page offset when
#    bands merge), x from an ink-regression transform, and pages 1-2 use a
#    dedicated medallion transform verified by rendered overlay.
import sqlite3, os, statistics

DECOR_X = (0.434, 51.3)            # ink regression over 15,284 full-line edges
DECOR_MEDALLION = (0.45, 0.385, 38, 288)  # pages 1-2 only, overlay-verified
GRID_TOP = [67 + 56.14 * i for i in range(15)]  # median slot tops, 523 pages
GRID_H = 41.0


def _segments(db):
    c = sqlite3.connect(db)
    rows = c.execute(
        """select page_number,sura_number,ayah_number,line_number,
           min(min(min_x,max_x)),max(max(min_x,max_x)),
           min(min(min_y,max_y)),max(max(min_y,max_y))
           from glyphs group by 1,2,3,4 order by 2,3,1,4""").fetchall()
    return [dict(page=p, sura=s, ayah=a, line=l, x0=x0, x1=x1, y0=y0, y1=y1)
            for p, s, a, l, x0, x1, y0, y1 in rows]


def _clip_and_pad(segs, xpad, ypad):
    # Horizontal: clip/pad at midpoint with neighbours on the same line.
    by_line = {}
    for g in segs:
        by_line.setdefault((g['page'], g['line']), []).append(g)
    for items in by_line.values():
        items.sort(key=lambda g: g['x0'])
        orig = [(g['x0'], g['x1']) for g in items]  # snapshot: no mutation drift
        for i, g in enumerate(items):
            left = orig[i - 1][1] if i else None
            right = orig[i + 1][0] if i + 1 < len(items) else None
            lo = g['x0'] - xpad
            hi = g['x1'] + xpad
            if left is not None:
                lo = max(lo, (left + g['x0']) / 2)
            if right is not None:
                hi = min(hi, (g['x1'] + right) / 2)
            g['x0'], g['x1'] = lo, hi
    # Vertical: pad clipped at half the gap to adjacent line slots.
    by_page = {}
    for g in segs:
        by_page.setdefault(g['page'], {}).setdefault(g['line'], []).append(g)
    for lines in by_page.values():
        slots = sorted(lines)
        bounds = {l: (min(g['y0'] for g in lines[l]),
                      max(g['y1'] for g in lines[l])) for l in slots}
        for i, l in enumerate(slots):
            top, bot = bounds[l]
            up = ypad
            down = ypad
            if i:
                up = min(up, max(0.0, (top - bounds[slots[i - 1]][1]) / 2))
            if i + 1 < len(slots):
                down = min(down, max(0.0, (bounds[slots[i + 1]][0] - bot) / 2))
            # Clip at the midpoint between line centres so tall glyph boxes
            # never overlap the neighbouring line's band.
            centre = (top + bot) / 2
            lo = hi = None
            if i:
                prev = bounds[slots[i - 1]]
                lo = ((prev[0] + prev[1]) / 2 + centre) / 2
            if i + 1 < len(slots):
                nxt = bounds[slots[i + 1]]
                hi = ((nxt[0] + nxt[1]) / 2 + centre) / 2
            for g in lines[l]:
                g['y0'] -= up
                g['y1'] += down
                if lo is not None:
                    g['y0'] = max(g['y0'], lo)
                if hi is not None:
                    g['y1'] = min(g['y1'], hi)
    return segs


def build_rects(db, W, H, transform=None, xpad=2.0, ypad=4.0):
    """Official-image themes: glyph space == image space (or simple offset)."""
    segs = _segments(db)
    if transform:
        sx, sy, ox, oy = transform
        for g in segs:
            g['x0'], g['x1'] = ox + g['x0'] * sx, ox + g['x1'] * sx
            g['y0'], g['y1'] = oy + g['y0'] * sy, oy + g['y1'] * sy
    return _finish(_clip_and_pad(segs, xpad, ypad), W, H)


def _finish(segs, W, H):
    out = {}
    for g in segs:
        x0, x1 = max(0.0, g['x0']), min(float(W), g['x1'])
        y0, y1 = max(0.0, g['y0']), min(float(H), g['y1'])
        rect = [g['page'], round(x0 / W * 100, 2), round(y0 / H * 100, 2),
                round((x1 - x0) / W * 100, 2), round((y1 - y0) / H * 100, 2)]
        out.setdefault(str(g['sura']), {}).setdefault(str(g['ayah']), []).append(rect)
    return out, len(segs), sum(len(v) for v in out.values())


def decor_bands(page, cache_dir):
    """Detected ink bands (15 line slots) for one decorated page image."""
    from PIL import Image
    import numpy as np
    path = os.path.join(cache_dir, '%03d.webp' % page)
    if not os.path.exists(path):
        import urllib.request
        os.makedirs(cache_dir, exist_ok=True)
        urllib.request.urlretrieve(
            'https://motakafi-mushaf.pages.dev/images/hafs/%03d.webp' % page, path)
    dec = np.array(Image.open(path).convert('RGB')).astype(int)
    dark = dec.max(axis=2) < 90
    proj = dark[55:906, 80:575].sum(axis=1)
    bands, s = [], None
    for i, v in enumerate(proj):
        if v > 8 and s is None:
            s = i
        if v <= 8 and s is not None:
            if i - s >= 3:
                bands.append([s + 55, i - 1 + 55])
            s = None
    merged = []
    for b in bands:
        if merged and b[0] - merged[-1][1] <= 6:
            merged[-1][1] = b[1]
        else:
            merged.append(b)
    merged = [b for b in merged if b[1] - b[0] >= 14]
    if len(merged) == 15:
        return merged
    # Bands merged where diacritics touch: grid model + per-page offset from
    # the unmerged bands (height < 60) matched to their nearest slot.
    offsets = []
    for t, b in merged:
        if b - t < 60:
            slot = min(range(15), key=lambda i: abs(GRID_TOP[i] - t))
            if abs(GRID_TOP[slot] - t) < 20:
                offsets.append(t - GRID_TOP[slot])
    off = statistics.median(offsets) if offsets else 0.0
    return [[GRID_TOP[i] + off, GRID_TOP[i] + off + GRID_H] for i in range(15)]


def build_decor_rects(db, cache_dir='/tmp/themes/decor'):
    segs = _segments(db)
    bands_cache = {}
    for g in segs:
        if g['page'] in (1, 2):
            sx, sy, ox, oy = DECOR_MEDALLION
            g['x0'], g['x1'] = ox + g['x0'] * sx, ox + g['x1'] * sx
            g['y0'], g['y1'] = oy + g['y0'] * sy, oy + g['y1'] * sy
        else:
            sx, ox = DECOR_X
            g['x0'], g['x1'] = ox + g['x0'] * sx, ox + g['x1'] * sx
            if g['page'] not in bands_cache:
                bands_cache[g['page']] = decor_bands(g['page'], cache_dir)
            top, bot = bands_cache[g['page']][g['line'] - 1]
            g['y0'], g['y1'] = top, bot
    return _finish(_clip_and_pad(segs, xpad=1.0, ypad=2.0), 654, 960)
