# Installs Chrome into the Debian that the app has unpacked. Root and no root share the result.
is_ready() { [ -x "$DEBIAN/opt/google/chrome/chrome" ] && [ ! -f "$DEBIAN.partial" ] && grep -q '^tab:' "$DEBIAN/etc/passwd"; }

copy_files() {
  chrome=$DEBIAN/etc/opt/chrome
  mkdir -p "$DEBIAN$APP_DIR" "$chrome/policies/managed" "$chrome/native-messaging-hosts"
  (cd "$HERE" && cp session.sh start.html keyboard-host audio-pump alive power andflix.crx update.xml "$DEBIAN$APP_DIR/")
  cp "$HERE/policy.json" "$chrome/policies/managed/andflix.json"
  cp "$HERE/native.json" "$chrome/native-messaging-hosts/app.andflix.keyboard.json"
  chmod -R 755 "$DEBIAN$APP_DIR" "$chrome"
  give_to_app "$DEBIAN$APP_DIR" "$chrome"
}

prepare_network() {
  rm -f "$DEBIAN/etc/resolv.conf"
  printf 'nameserver 1.1.1.1\nnameserver 8.8.8.8\n' > "$DEBIAN/etc/resolv.conf"
  echo debian > "$DEBIAN/etc/hostname"
  printf '127.0.0.1 localhost debian\n::1 localhost\n' > "$DEBIAN/etc/hosts"
}

# proot replaces hard links with symbolic links to the full Android path. This makes that path work inside Debian too.
link_own_path() {
  mkdir -p "$DEBIAN$FILES"
  ln -sfn / "$DEBIAN$DEBIAN"
}

setup() {
  is_ready && return
  [ -d "$DEBIAN.new" ] || die "Debian was not downloaded."
  [ -z "$(debian_pids)" ] && unmount_debian || die "An earlier setup is still running. Restart the device and try again."
  rm -rf "${DEBIAN:?}" && mv "$DEBIAN.new" "$DEBIAN" && touch "$DEBIAN.partial" || die "Cannot replace the earlier setup."

  prepare_network
  link_own_path
  mount_debian || die "Mounting failed."
  echo "Installing Chrome. This takes a few minutes…"
  cp "$HERE/install.sh" "$DEBIAN/root/install.sh"
  as_root APP_UID=$APP_UID /bin/bash /root/install.sh 2>"$HERE/install.log"
  result=$?
  rm -f "$DEBIAN/root/install.sh"
  unmount_debian && give_to_app "$DEBIAN" "$DEBIAN.partial"
  [ $result = 0 ] || { tail -5 "$HERE/install.log"; die "Installing Chrome failed."; }
  rm -f "$DEBIAN.partial"
  is_ready || die "Setup is incomplete."
}

remove() {
  stop
  unmount_debian || die "Still in use. Restart the device and try again."
  rm -rf "${DEBIAN:?}" "${DEBIAN:?}.new" "${DEBIAN:?}.partial"
}
