#!/bin/bash
# medir.sh [compilar] [regressao] [jogo] [blender]: how long the same work takes here. Without a name, all of it, one at a time.
source "$(dirname "$0")/ambiente.sh"; cd "$REPO" || exit 1; O="$BLEACH_RASCUNHO/medida"; mkdir -p "$O"; [ $# = 0 ] && set -- compilar regressao jogo blender
conta() { local a=$(date +%s); "${@:2}"; echo "== $1: $(($(date +%s) - a)) s"; }
for q in "$@"; do case $q in
  compilar)  conta "compilar do zero" "$AQUI/gradle.sh" "$O/compilar.log" compileJava --rerun-tasks ;;
  regressao) conta "regressão" "$AQUI/gradle.sh" "$O/regressao.log" regressionTest ;;
  jogo)      conta "testes do jogo" "$AQUI/gradle.sh" "$O/jogo.log" runGameTestServer ;;
  blender)   conta "4 quadros no Blender (a primeira vez no Mac compila para a placa: conte a segunda)" env TEMA=medida "$BLENDER_PY" "$AQUI/rascunho/t1.py" '[["a",1,10,"lado"],["b",2,30,"fp"],["c",3,12,"lado"],["d",4,30,"lado"]]' ;;
esac; done
