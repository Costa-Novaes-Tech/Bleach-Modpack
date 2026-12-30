#!/bin/bash
# gravar.sh <cases.txt> <out dir> [fps]: plays the cases in the real game and leaves one video of each. Runs in the current folder when it has a gradlew, else in the repository.
# On a Mac the game opens on the screen, with the graphics card: do not cover it nor click on it. In the cloud there is no card and no sound.
# Give it whole paths. LARGURA and ALTURA change the size of the window (1260 x 792, the one the user plays in).
source "$(dirname "$0")/ambiente.sh"; casos="$1"; saida="$2"; fps="${3:-20}"
[ -x ./gradlew ] || cd "$REPO" || exit 1
mkdir -p "$saida" run/fluxo-qa; [ -f run/fluxo-qa/options.txt ] || printf 'lang:pt_br\nonboardAccessibility:false\n' > run/fluxo-qa/options.txt
tarefa=(runClient -PfluxoQa=true "-PfluxoQaCases=$casos" "-PfluxoQaOut=$saida" "-PfluxoQaFps=$fps" "-PfluxoQaWidth=${LARGURA:-1260}" "-PfluxoQaHeight=${ALTURA:-792}")
if [ -n "$MAC" ]; then "$AQUI/gradle.sh" "$saida.log" "${tarefa[@]}"
else LIBGL_ALWAYS_SOFTWARE=1 nice -n 10 xvfb-run -a -s '-screen 0 1280x800x24' "$AQUI/gradle.sh" "$saida.log" "${tarefa[@]}"; fi
grep -aE 'FLUXO DONE|FLUXO end|Kido meshes un' "$saida.log" | cut -c1-200; ls "$saida"
