#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/device-verification"
mkdir -p "$out"
exec > >(tee "$out/acceleration.txt") 2>&1
echo "Runner: $(uname -srmo)"
echo "Runner user: $(id)"
grep -m1 -E '^(flags|Features)' /proc/cpuinfo || true
# Hosted runner kernels may have KVM built in, preloaded, or available as a module.
# Permission repair is limited to the ephemeral runner's device node.
if [[ ! -c /dev/kvm ]]; then
  sudo modprobe kvm || true
  if grep -qw vmx /proc/cpuinfo; then
    sudo modprobe kvm_intel || true
  elif grep -qw svm /proc/cpuinfo; then
    sudo modprobe kvm_amd || true
  fi
fi
if command -v udevadm >/dev/null && [[ -d /etc/udev/rules.d ]]; then
  echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
  sudo udevadm control --reload-rules || true
  sudo udevadm trigger --name-match=kvm || true
  sudo udevadm settle --timeout=10 || true
fi
if [[ -c /dev/kvm ]]; then
  sudo chmod 0666 /dev/kvm || true
  ls -l /dev/kvm
fi
disable=true
if [[ -c /dev/kvm && -r /dev/kvm && -w /dev/kvm ]]; then
  # Opening the node alone is not enough: check the KVM API ioctl.
  if python3 - <<'PY'
import fcntl, os
fd = os.open("/dev/kvm", os.O_RDWR)
try:
    version = fcntl.ioctl(fd, 0xAE00, 0)
    print("KVM API version:", version)
    if version != 12:
        raise SystemExit(1)
    vm = fcntl.ioctl(fd, 0xAE01, 0)
    os.close(vm)
finally:
    os.close(fd)
PY
  then
    disable=false
    emulator="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/emulator/emulator"
    if [[ -x "$emulator" ]] && ! "$emulator" -accel-check; then
      disable=true
    fi
  fi
fi
if [[ "$disable" == false ]]; then
  echo "Hardware acceleration is usable."
else
  echo "::warning::KVM is unavailable or unusable; using software CPU emulation. The same instrumentation and screenshot gates remain mandatory."
fi
echo "disable=$disable" >> "$GITHUB_OUTPUT"
