#!/bin/bash
# gradle.sh <log> <task...>: Gradle in the current folder, at most VAGAS at a time in the whole machine. Prints only the lines that matter.
source "$(dirname "$0")/ambiente.sh"; log="$1"; shift
[ -x ./gradlew ] || cd "$REPO" || exit 1
VAGAS=${VAGAS:-$([ -n "$MAC" ] && echo 1 || echo 2)}; T="$BLEACH_RASCUNHO/vagas"; mkdir -p "$T" "$(dirname "$log")"; minha=
while [ -z "$minha" ]; do
  for i in $(seq 1 "$VAGAS"); do
    v="$T/$i"
    if mkdir "$v" 2>/dev/null; then echo $$ > "$v/pid"; minha="$v"; break; fi
    dono="$(cat "$v/pid" 2>/dev/null)"; [ -n "$dono" ] && ! kill -0 "$dono" 2>/dev/null && rm -f "$v/pid" && rmdir "$v" 2>/dev/null
  done
  [ -z "$minha" ] && sleep 2
done
trap 'rm -f "$minha/pid"; rmdir "$minha" 2>/dev/null' EXIT
./gradlew "$@" --console=plain > "$log" 2>&1; r=$?
grep -aE 'error:|required tests|failed!|AssertionError|^BUILD' "$log" | head -30; echo "PASS: $(grep -acE '^PASS' "$log")"; exit $r
