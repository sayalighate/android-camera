#!/usr/bin/env bash
# Validates .kiro agents (JSON), skills (frontmatter) and steering (frontmatter).
set -euo pipefail
cd "$(dirname "$0")/.."
fail=0

for f in .kiro/agents/*.json; do
  python3 - "$f" <<'PY' || fail=1
import json, sys, os
p = sys.argv[1]
d = json.load(open(p))
for k in ("name", "description", "prompt"):
    if not d.get(k):
        sys.exit(f"{p}: missing '{k}'")
if d["name"] != os.path.basename(p)[:-5]:
    sys.exit(f"{p}: name must match filename")
PY
done

for f in .kiro/skills/*/SKILL.md; do
  dir=$(basename "$(dirname "$f")")
  head -1 "$f" | grep -q '^---$' || { echo "$f: missing frontmatter"; fail=1; }
  grep -q "^name: $dir\$" "$f" || { echo "$f: name must be '$dir'"; fail=1; }
  grep -q '^description: ' "$f" || { echo "$f: missing description"; fail=1; }
done

for f in .kiro/steering/*.md; do
  [ "$(basename "$f")" = README.md ] && continue
  grep -q '^inclusion: ' "$f" || { echo "$f: missing inclusion"; fail=1; }
done

[ "$fail" -eq 0 ] && echo "Kiro config OK"
exit "$fail"
