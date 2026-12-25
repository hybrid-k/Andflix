nothing_left() { [ -z "$(debian_pids)" ]; }

browser_pid() { ps -A -o PID,CMDLINE | grep ' /opt/google/chrome/chrome ' | grep -v -e --type= -e grep | awk '{print $1}'; }
browser_closed() { [ -z "$(browser_pid)" ]; }

# Chrome saves the sign-in while it closes, so it goes before the programs it depends on.
close_browser() {
  pid=$(browser_pid)
  [ -n "$pid" ] || return 0
  kill -TERM $pid
  kill -CONT $(debian_pids) 2>/dev/null
  wait_until 50 browser_closed
}

stop() {
  echo $$ > "$STOP_PID"
  close_browser
  pids=$(debian_pids)
  [ -z "$pids" ] || { kill -TERM $pids; kill -CONT $pids; } 2>/dev/null
  wait_until 25 nothing_left || kill -KILL $(debian_pids) 2>/dev/null
  ! pid_alive "$DISPLAY_PID" || kill "$(cat "$DISPLAY_PID")"
  rm -f "$DISPLAY_PID"
  wait_until 20 unmount_debian
  rm -f "$STOP_PID"
}
