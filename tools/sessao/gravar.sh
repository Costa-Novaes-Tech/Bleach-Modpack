#!/bin/bash
# gravar.sh <cases.txt> <out dir> [fps]: plays the cases in the real game and leaves one video of each, with the sound of the game. Runs in the current folder when it has a gradlew, else in the repository.
# On a Mac the game opens on the screen, with the graphics card: the mouse and the keyboard do nothing in it. It makes no noise, and the volume of the computer does not change the recording. In the cloud there is no card.
# Give it whole paths. LARGURA and ALTURA change the size of the window (1260 x 792, the one the user plays in).
# SHADER=ultra|light|balanced|high turns on Oculus with the shader of the project (render-lab/g2_5). MEMORIA=4G gives the game more memory.
source "$(dirname "$0")/ambiente.sh"; casos="$1"; saida="$2"; fps="${3:-20}"
[ -x ./gradlew ] || cd "$REPO" || exit 1
mkdir -p "$saida" run/fluxo-qa; [ -f run/fluxo-qa/options.txt ] || printf 'lang:pt_br\nonboardAccessibility:false\n' > run/fluxo-qa/options.txt
tarefa=(runClient -PfluxoQa=true "-PfluxoQaCases=$casos" "-PfluxoQaOut=$saida" "-PfluxoQaFps=$fps" "-PfluxoQaWidth=${LARGURA:-1260}" "-PfluxoQaHeight=${ALTURA:-792}")
[ -n "$MEMORIA" ] && tarefa+=("-Pmemoria=$MEMORIA")
if [ -n "$SHADER" ]; then
  pacote=BleachPrototype-G2.5; P=run/fluxo-qa/shaderpacks; mkdir -p "$P" run/fluxo-qa/config
  # The same choices as tools/antigravity/sync_playtest_env.ps1; balanced is the pack as it comes.
  case "$SHADER" in
    ultra)    op='BLEACH_SHADOWS=false BLEACH_BLOOM=false BLEACH_GODRAYS=false BLEACH_CLOUD_STEPS=3 shadowMapResolution=512 shadowDistance=48.0 BLEACH_BLOOM_STRENGTH=0.00' ;;
    light)    op='BLEACH_SHADOWS=true BLEACH_BLOOM=false BLEACH_GODRAYS=false BLEACH_CLOUD_STEPS=3 BLEACH_SHADOW_TAPS=1 shadowMapResolution=512 shadowDistance=48.0 BLEACH_BLOOM_STRENGTH=0.00' ;;
    balanced) op= ;;
    high)     op='BLEACH_SHADOWS=true BLEACH_CLOUD_STEPS=8 BLEACH_SHADOW_TAPS=9 shadowMapResolution=1536 shadowDistance=96.0 BLEACH_EXPOSURE=1.10 BLEACH_SATURATION=1.15 BLEACH_TINT_STRENGTH=0.50 BLEACH_BLOOM_STRENGTH=0.65' ;;
    *) echo "SHADER: ultra, light, balanced ou high"; exit 1 ;;
  esac
  mkdir -p "$P/$pacote"; cp -R render-lab/g2_5/shaderpack/. "$P/$pacote/"; [ "$SHADER" = ultra ] && rm -f "$P/$pacote/shaders/shadow.vsh" "$P/$pacote/shaders/shadow.fsh"; printf '%s\n' $op > "$P/$pacote.txt"
  printf 'enableShaders=true\nshaderPack=%s\ndisableUpdateMessage=true\n' "$pacote" > run/fluxo-qa/config/oculus.properties
  tarefa+=(-PrenderPilot=true -PshaderPilot=true)
fi
if [ -n "$MAC" ]; then "$AQUI/gradle.sh" "$saida.log" "${tarefa[@]}"
else LIBGL_ALWAYS_SOFTWARE=1 nice -n 10 xvfb-run -a -s '-screen 0 1280x800x24' "$AQUI/gradle.sh" "$saida.log" "${tarefa[@]}"; fi
grep -aE 'FLUXO DONE|FLUXO end|FLUXO sound|Kido meshes un|Using shaderpack|Failed to (create|load) shader' "$saida.log" | cut -c1-200; ls "$saida"
