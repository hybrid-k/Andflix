# With root: enters Debian with chroot. Everything it leaves behind belongs to the app, so proot can use it too.

# LABEL is the sandbox that Android gave to the app. Files are labelled after the process that creates them,
# so this script takes on the level of that sandbox.
LEVEL=s0${LABEL#*:s0}
if [ -z "$LEVELLED" ]; then
  own=$(id -Z)
  export LEVELLED=1
  exec runcon "${own%%:s0*}:$LEVEL" /system/bin/sh "$0" "$@"
fi

is_mounted() { grep -q " $DEBIAN/$1 " /proc/mounts; }

as_root() {
  chroot $DEBIAN /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/root LC_ALL=C DEBIAN_FRONTEND=noninteractive "$@"
}

# Chrome gives up root, then enters the sandbox of the app.
as_user() {
  chroot $DEBIAN /usr/bin/setpriv --reuid=$APP_UID --regid=$APP_UID --groups=$APP_UID,3003 --no-new-privs \
    /bin/sh -c 'echo -n "$0" > /proc/self/attr/current && exec "$@"' "$LABEL" \
    /usr/bin/env -i PATH=$DEBIAN_PATH HOME=/home/tab USER=tab LANG=C.UTF-8 "$@"
}

give_to_app() { chown -Rh $APP_UID:$APP_UID "$@"; }
debian_pids() { ls -ld /proc/[0-9]*/root 2>/dev/null | grep -- "-> $DEBIAN\$" | sed 's|.*/proc/\([0-9]*\)/root .*|\1|'; }

# Labelled like the app's own files, so that the sandbox lets Chrome use them.
mount_tmpfs() {
  mount -t tmpfs -o mode=$2,nosuid tmpfs $DEBIAN/$1 && chcon u:object_r:app_data_file:$LEVEL $DEBIAN/$1
}

mount_dev() {
  mount_tmpfs dev 755 || return 1
  while read name major minor; do
    mknod -m 666 $DEBIAN/dev/$name c $major $minor
    chcon "$(ls -Z /dev/$name | cut -d' ' -f1)" $DEBIAN/dev/$name
  done <<EOF
null 1 3
zero 1 5
full 1 7
random 1 8
urandom 1 9
tty 5 0
EOF
  mkdir $DEBIAN/dev/pts $DEBIAN/dev/shm
  ln -s /proc/self/fd $DEBIAN/dev/fd
  ln -s pts/ptmx $DEBIAN/dev/ptmx
  mount -t devpts -o newinstance,ptmxmode=666,mode=620,gid=5 devpts $DEBIAN/dev/pts
  mount_tmpfs dev/shm 1777
}

mount_debian() {
  is_mounted proc || mount -t proc proc $DEBIAN/proc
  is_mounted sys || mount -t sysfs -o ro sysfs $DEBIAN/sys
  is_mounted dev || mount_dev
  mkdir -p $DEBIAN$FONTS
  is_mounted ${FONTS#/} || mount -o bind,ro /system/fonts $DEBIAN$FONTS
  is_mounted tmp || mount_tmpfs tmp 1777
}

unmount_debian() {
  for point in ${FONTS#/} tmp dev/shm dev/pts dev sys proc; do
    ! is_mounted $point || umount $DEBIAN/$point || return 1
  done
}
