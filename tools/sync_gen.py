#!/usr/bin/env python3
"""Generate exact ayah start timings inside full-surah MP3s.

Method: the ayah-by-ayah files are cut from the same recording as the
full-surah files (verified: normalized cross-correlation ~1.0), but the
pauses between ayahs were trimmed from the ayah files.  So cumulative
ayah durations drift; instead each ayah segment is located inside the
surah audio by normalized cross-correlation in a small search window
after the previous ayah's end.  Result: start time of every ayah in
the full-surah file, accurate to ~1/8000 s of the match.
"""
import subprocess, sys, os, json
import numpy as np

SR = 8000

def pcm(path):
    r = subprocess.run(["ffmpeg", "-v", "quiet", "-i", path, "-ac", "1",
                        "-ar", str(SR), "-f", "f32le", "-"],
                       capture_output=True)
    return np.frombuffer(r.stdout, dtype=np.float32)

def best_lag(full, seg, lo, hi):
    """Normalized cross-correlation of seg in full[lo:hi]; return (lag, score)."""
    lo = max(0, lo); hi = min(len(full), hi)
    win = full[lo:hi]
    if len(win) < len(seg):
        return None, -1
    n = 1 << int(np.ceil(np.log2(len(win) + len(seg))))
    c = np.fft.irfft(np.fft.rfft(win, n) * np.fft.rfft(seg[::-1], n), n)
    valid = c[len(seg) - 1:len(win)]
    # normalize by local energy
    cs = np.concatenate([[0], np.cumsum(win.astype(np.float64) ** 2)])
    energy = cs[len(seg):len(seg) + len(valid)] - cs[:len(valid)]
    denom = np.sqrt(np.maximum(energy, 1e-12)) * np.linalg.norm(seg)
    norm = valid / np.maximum(denom, 1e-12)
    k = int(np.argmax(norm))
    return lo + k, float(norm[k])

def surah_timings(surah_path, ayah_paths):
    full = pcm(surah_path)
    starts, scores = [], []
    prev_end = 0
    for i, ap in enumerate(ayah_paths):
        seg = pcm(ap)
        if i == 0:
            lo, hi = 0, min(len(full), 20 * SR)
        else:
            lo = prev_end - SR // 2
            hi = prev_end + 4 * SR + len(seg)
        lag, score = best_lag(full, seg, lo, hi)
        if score < 0.85:  # widen search
            lag2, score2 = best_lag(full, seg, max(0, prev_end - 5 * SR),
                                    prev_end + 30 * SR + len(seg))
            if score2 > score:
                lag, score = lag2, score2
        starts.append(round(lag / SR, 3))
        scores.append(round(score, 4))
        prev_end = lag + len(seg)
    return starts, scores, len(full) / SR

if __name__ == "__main__":
    # test mode: sync_gen.py test
    if len(sys.argv) > 1 and sys.argv[1] == "test":
        for s, name, count in [(1, "001 - الفاتحة", 7), (112, "112 - الإخلاص", 4),
                               (36, "036 - يس", 83)]:
            starts, scores, total = surah_timings(
                f"/tmp/sync-proof/surah/{name}.mp3",
                [f"/tmp/sync-proof/ayah/{s:03d}{a:03d}.mp3" for a in range(1, count + 1)])
            print(s, name, "total", round(total, 2))
            print(" starts", starts[:12], "..." if count > 12 else "")
            print(" minscore", min(scores), "last", starts[-1])
