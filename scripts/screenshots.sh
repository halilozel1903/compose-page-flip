#!/usr/bin/env bash
# Captures README screenshots of the sample book on a running emulator.
#
#   bash scripts/screenshots.sh fold    # an unfolded foldable: two pages side by side
#   bash scripts/screenshots.sh phone   # a phone: one page
set -euo pipefail
source "$(dirname "$0")/screenshot-lib.sh"

# scene <scene> <page index> <file> [how far the turn is held]. "turning" scenes hold the leaf in mid-air.
scene() {
  fresh_launch --es scene "$1" --ei page "$2" --ef held "${4:-0.3}"
  wait_for_scene "$1" 60
  capture "$3" "Cover"
}

install_sample
set_night_mode light
if [ "${1:-fold}" = fold ]; then
  scene spread 3 fold-spread
  scene turning 3 fold-turning
else
  scene page 3 phone-page
  scene turning 3 phone-turning 0.6
fi
