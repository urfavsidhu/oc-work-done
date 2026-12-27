#!/bin/sh
set -eu

destination="${1:-/models}"
mkdir -p "$destination"
tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT HUP INT TERM

fetch_verified() {
  url="$1"
  file="$2"
  expected="$3"
  temporary="$tmpdir/$file"
  curl --fail --location --retry 3 --silent --show-error "$url" --output "$temporary"
  printf '%s  %s\n' "$expected" "$temporary" | sha256sum --check --status
  install -m 0444 "$temporary" "$destination/$file"
}

# These are build-time downloads only. The application never downloads model files.
fetch_verified \
  'https://huggingface.co/DavG25/modnet-pretrained-models/resolve/6563459/models/modnet_photographic_portrait_matting.onnx' \
  'modnet_photographic_portrait_matting.onnx' \
  '07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9'
fetch_verified \
  'https://huggingface.co/opencv/opencv_zoo/resolve/d4938dfc9d4ec5d098bfa33e98b3f3345a236586/models/face_detection_yunet/face_detection_yunet_2023mar.onnx' \
  'face_detection_yunet_2023mar.onnx' \
  '8f2383e4dd3cfbb4553ea8718107fc0423210dc964f9f4280604804ed2552fa4'
