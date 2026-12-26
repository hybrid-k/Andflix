#!/bin/bash
# Runs inside Debian as the "tab" user: window manager, sound, Chrome.
export XDG_RUNTIME_DIR=/tmp/run-tab
APP=/opt/andflix
PIPE=$XDG_RUNTIME_DIR/sound

if [ -z "$DBUS_SESSION_BUS_ADDRESS" ]; then
  mkdir -p -m 700 $XDG_RUNTIME_DIR
  exec dbus-run-session -- "$0"
fi

start_sound() {
  rm -f $PIPE
  pulseaudio -n --daemonize=no --use-pid-file=no --exit-idle-time=-1 --log-target=stderr --log-level=warning \
    -L module-native-protocol-unix \
    -L "module-pipe-sink sink_name=andflix file=$PIPE format=s16le rate=48000 channels=2" \
    -L "module-suspend-on-idle timeout=3" &
  for _ in $(seq 150); do
    [ -p $PIPE ] && [ -S $XDG_RUNTIME_DIR/pulse/native ] && break
    sleep 0.02
  done
  $APP/audio-pump $PIPE &
}

start_sound
for _ in $(seq 500); do [ -S /tmp/.X11-unix/X0 ] && break; sleep 0.02; done
openbox --sm-disable &
$APP/alive &

# Android 12 and later kill an app's processes when the whole device has more than 32 of them, so Chrome runs in as few as it can.
FEWER=NetworkServiceInProcess2
SEPARATE=StorageServiceOutOfProcess,AudioServiceOutOfProcess,PreloadTopChromeWebUI,SpareRendererForSitePerProcess
# The address bar is never seen, but its lists are web pages that would take memory.
ADDRESS_BAR=WebUIOmniboxPopup,WebUIOmniboxAimPopup,WebUIOmniboxFullPopup

FLAGS=(
  --no-sandbox --test-type
  --no-first-run --no-default-browser-check --password-store=basic
  --kiosk --hide-scrollbars --hide-crash-restore-bubble --force-dark-mode
  --ozone-platform=x11 --touch-events=enabled --overscroll-history-navigation=0
  --disable-gpu --disable-gpu-watchdog --disable-hang-monitor
  --autoplay-policy=no-user-gesture-required
  --no-zygote --in-process-gpu
  --enable-features=$FEWER --disable-features=$SEPARATE,$ADDRESS_BAR
  --force-device-scale-factor="$SCALE"
)
exec /opt/google/chrome/chrome "${FLAGS[@]}" $EXTRA_FLAGS file://$APP/start.html
