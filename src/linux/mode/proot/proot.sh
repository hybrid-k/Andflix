# Without root: enters Debian with proot.
enter() {
  LD_LIBRARY_PATH=$LIBS PROOT_LOADER=$LIBS/libproot-loader.so PROOT_TMP_DIR=$DEBIAN/tmp \
    "$LIBS/libproot.so" --kill-on-exit --link2symlink --rootfs="$DEBIAN" --cwd=/ \
    --bind=/dev --bind=/proc --bind=/sys --bind=/proc/self/fd:/dev/fd --bind="$DEBIAN/tmp/shm:/dev/shm" --bind="/system/fonts:$FONTS" "$@"
}

as_root() {
  enter --root-id /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/root LC_ALL=C DEBIAN_FRONTEND=noninteractive "$@"
}

as_user() {
  enter /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/home/tab USER=tab LANG=C.UTF-8 "$@"
}

give_to_app() { :; }
debian_pids() { ls -l /proc/[0-9]*/exe 2>/dev/null | grep "/libproot-loader" | sed 's|.*/proc/\([0-9]*\)/exe .*|\1|'; }

# A session that was started with root may still be closing.
free_of_root() { [ ! -e "$DEBIAN/proc/version" ]; }

mount_debian() {
  wait_until 100 free_of_root || die "Andflix is still running with root. Turn it off or restart the device."
  rm -rf "${DEBIAN:?}/tmp"
  mkdir -p "$DEBIAN/tmp/shm" "$DEBIAN/dev" "$DEBIAN$FONTS"
  chmod 1777 "$DEBIAN/tmp" "$DEBIAN/tmp/shm"
}
unmount_debian() { wait_until 100 free_of_root; }
