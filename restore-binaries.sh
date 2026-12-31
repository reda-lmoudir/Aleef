#!/bin/sh
# The fonts and launcher icons are stored base64-encoded under binaries/
# because they were published through a text-only push. Run this once after
# cloning to restore them to their real locations.
set -e; cd "$(dirname "$0")"
find binaries -name '*.b64' | while read -r f; do
  out="${f#binaries/}"; out="${out%.b64}"
  mkdir -p "$(dirname "$out")"
  base64 -d "$f" > "$out"
  echo "restored $out"
done
