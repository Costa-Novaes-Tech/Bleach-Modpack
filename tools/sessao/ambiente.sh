# Read by the others (source). Nothing here writes to the repository. Works with the bash 3.2 of a Mac.
AQUI="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; REPO="$(cd "$AQUI/../.." && pwd)"
export BLEACH_RASCUNHO="${BLEACH_RASCUNHO:-$HOME/bleach-rascunho}"; mkdir -p "$BLEACH_RASCUNHO"
BLENDER_PY="${BLENDER_PY:-$BLEACH_RASCUNHO/ferramentas/blender/bin/python}"
MAC=; [ "$(uname)" = Darwin ] && MAC=1
