#!/bin/bash
# preparar-mac.sh: says what this machine has and what is missing. It installs nothing; the commands it shows are for who decides.
source "$(dirname "$0")/ambiente.sh"; falta=0
tem() { if eval "$2" >/dev/null 2>&1; then echo "  ok     $1"; else echo "  FALTA  $1"; echo "           $3"; falta=1; fi; }
echo "Bleach Mod em $REPO"; echo "Rascunhos em $BLEACH_RASCUNHO"
[ -n "$MAC" ] && { echo "$(sysctl -n machdep.cpu.brand_string), $(($(sysctl -n hw.memsize) / 1073741824)) GB, $(sysctl -n hw.ncpu) núcleos"; pmset -g 2>/dev/null | grep -E '^ sleep' ; }
df -h "$REPO" | awk 'NR==2 {print "Livre no disco: " $4}'
tem "Java 17"              "/usr/libexec/java_home -v 17 || java -version 2>&1 | grep -qE '\"(17|21)'" "brew install --cask temurin@17"
tem "ffmpeg"               "command -v ffmpeg"                              "brew install ffmpeg"
tem "ImageMagick"          "command -v magick || command -v montage"        "brew install imagemagick"
tem "Fonte DejaVu (pranchas)" "ls ~/Library/Fonts/DejaVuSans.ttf /Library/Fonts/DejaVuSans.ttf /usr/share/fonts/truetype/dejavu/DejaVuSans.ttf 2>/dev/null | grep -q ." "brew install --cask font-dejavu"
tem "Python 3.13"          "command -v python3.13"                          "brew install python@3.13"
tem "Blender em Python"    "'$BLENDER_PY' -c 'import bpy'"                  "python3.13 -m venv '$BLEACH_RASCUNHO/ferramentas/blender' && '$BLENDER_PY' -m pip install bpy==5.3.1 numpy pillow"
tem "Pillow nesse Python"  "'$BLENDER_PY' -c 'import PIL, numpy'"           "'$BLENDER_PY' -m pip install numpy pillow"
tem "gh (GitHub)"          "command -v gh"                                  "brew install gh"
tem "Codex com login"      "codex login status 2>&1 | grep -qi logged.in"   "npm install -g @openai/codex e depois: codex login"
tem "CodeGraph (opcional)" "command -v codegraph"                           "ver o CLAUDE.md; sem ele, siga sem"
[ $falta = 0 ] && echo "Tudo pronto." || echo "O que falta está acima, com o comando ao lado."
