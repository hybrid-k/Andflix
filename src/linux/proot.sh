# Enters Debian with proot, which needs no root.
enter() {
  LD_LIBRARY_PATH=$LIBS PROOT_LOADER=$LIBS/libproot-loader.so PROOT_TMP_DIR=$DEBIAN/tmp \
    "$LIBS/libproot.so" --kill-on-exit --link2symlink --rootfs="$DEBIAN" --cwd=/ \
    --sysvipc --bind=/dev --bind=/proc --bind=/sys --bind=/proc/self/fd:/dev/fd --bind="$DEBIAN/tmp/shm:/dev/shm" --bind="/system/fonts:$FONTS" "$@"
}

# Debian's own programs want to be root. proot only makes them believe it.
as_root() {
  enter --root-id /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/root LC_ALL=C DEBIAN_FRONTEND=noninteractive "$@"
}

as_user() {
  enter /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/home/tab USER=tab LANG=C.UTF-8 "$@"
}

debian_pids() { ls -l /proc/[0-9]*/exe 2>/dev/null | grep "/libproot-loader" | sed 's|.*/proc/\([0-9]*\)/exe .*|\1|'; }

prepare_folders() {
  rm -rf "${DEBIAN:?}/tmp"
  mkdir -p "$DEBIAN/tmp/shm" "$DEBIAN/dev" "$DEBIAN$FONTS"
  chmod 1777 "$DEBIAN/tmp" "$DEBIAN/tmp/shm"
}
