#!/system/bin/sh
# Run by the app. MODE is "chroot" (root) or "proot" (no root).
HERE=$(cd "$(dirname "$0")" && pwd)
DEBIAN=${FILES:?}/debian
APP_UID=$(stat -c %u "$FILES")
APP_DIR=/opt/andflix
FONTS=/usr/share/fonts/android
DEBIAN_PATH=/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
NOT_SET_UP=21
umask 022

die() { echo "$*"; exit 1; }
background() { setsid sh "$HERE/main.sh" "$1" >"$HERE/$1.log" 2>&1 </dev/null & }
pid_alive() { [ -f "$1" ] && kill -0 "$(cat "$1")" 2>/dev/null; }
wait_until() { # tries, command: checks every 0.1 s
  tries=$1; shift
  while ! "$@"; do
    [ $((tries -= 1)) -gt 0 ] || return 1
    sleep 0.1
  done
}

for part in $MODE extension setup start stop; do . "$HERE/$part.sh"; done

case "$1" in
  start) is_ready || exit $NOT_SET_UP; start ;;
  setup) setup && start ;;
  stop) stop ;;
  remove) remove ;;
  session) run_session ;;
  power) run_power ;;
  *) echo "usage: main.sh start|setup|stop|remove"; exit 2 ;;
esac
