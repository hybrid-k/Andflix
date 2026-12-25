# The app opens the player when it reads "@display".
DISPLAY_PID=$HERE/display.pid
STOP_PID=$HERE/stop.pid
SOCKET=$DEBIAN/tmp/.X11-unix/X0

not_stopping() { ! pid_alive "$STOP_PID"; }
display_ready() { [ -S $SOCKET ]; }
chrome_ready() { ps -A -o CMDLINE | grep -q '[-]-type=renderer'; }

# Cores come in groups that share a clock. Picks the fastest group of three or more, but not the slowest one of several.
fast_cores() {
  for group in /sys/devices/system/cpu/cpufreq/policy*; do
    echo "$(cat $group/cpuinfo_max_freq) $(cat $group/related_cpus)"
  done | sort -n | awk '{ if (NR == 1) slowest = $0; else if (NF > 3) best = $0 } END { print (NR == 1 ? slowest : best) }' | cut -d' ' -f2-
}

# Playback spread over all cores looks like little work, so Android lowers the clock and frames are dropped.
# Kept together, it holds the clock up and uses less CPU. Everything started afterwards inherits this.
use_fast_cores() {
  mask=0
  for core in $(fast_cores); do mask=$((mask | 1 << core)); done
  [ $mask = 0 ] || taskset -p $(printf %x $mask) $$ >/dev/null
}

start_display() {
  mkdir -p $DEBIAN/tmp/.X11-unix && chmod 1777 $DEBIAN/tmp/.X11-unix
  TMPDIR=$DEBIAN/tmp XKB_CONFIG_ROOT=$DEBIAN/usr/share/X11/xkb CLASSPATH=$APK \
    setsid /system/bin/app_process / com.termux.x11.CmdEntryPoint :0 >"$HERE/display.log" 2>&1 </dev/null &
  echo $! > "$DISPLAY_PID"
}

all_extensions_installed() {
  for id in $EXTENSIONS; do
    ls -d $DEBIAN/home/tab/.config/google-chrome/Default/Extensions/${id}_* >/dev/null 2>&1 || return 1
  done
}

# Straight to Netflix if all extensions are installed. Otherwise a page that waits for them.
start_url() {
  if all_extensions_installed
  then echo https://www.netflix.com/browse
  else echo file://$APP_DIR/start.html
  fi
}

run_session() {
  as_user APP_ID=$APP_ID MODE=$MODE DISPLAY=:0 SCALE="$SCALE" START_URL="$(start_url)" EXTRA_FLAGS="$EXTRA_FLAGS" $APP_DIR/session.sh
  not_stopping && stop
}

run_power() {
  as_root APP_ID=$APP_ID $APP_DIR/power
  [ $? = 10 ] && stop
}

start() {
  wait_until 100 not_stopping || kill -KILL "$(cat "$STOP_PID")"
  if pid_alive "$DISPLAY_PID"; then
    display_ready && [ -n "$(browser_pid)" ] && echo @display && return
    stop >/dev/null
  fi
  use_fast_cores 2>/dev/null
  copy_files
  mount_debian || die "Mounting failed."
  start_display
  background session
  wait_until 100 display_ready || { stop; tail -5 "$HERE/display.log"; die "The display did not start."; }
  echo @display
  wait_until 300 chrome_ready || { tail -5 "$HERE/session.log"; stop; die "Chrome did not start."; }
  [ $MODE = proot ] || background power
}
