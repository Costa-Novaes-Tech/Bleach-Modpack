#!/bin/bash
# folha.sh <video> <out.jpg> [frame step] [columns] [rows]: a sheet with one frame out of every step, to look at.
ffmpeg -v error -y -i "$1" -vf "select='not(mod(n,${3:-3}))',scale=480:-1,tile=${4:-5}x${5:-4}" -frames:v 1 -q:v 3 "$2"
