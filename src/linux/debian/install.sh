#!/bin/bash
# Runs once inside a fresh Debian: Chrome from Google's signed repository, plus what it needs.
set -e
KEY=/usr/share/keyrings/google-chrome-setup.asc
LIST=/etc/apt/sources.list.d/chrome-setup.list

cat > /etc/apt/apt.conf.d/99andflix <<EOF
APT::Sandbox::User "root";
Acquire::Languages "none";
EOF
cat > /etc/dpkg/dpkg.cfg.d/andflix <<EOF
force-unsafe-io
path-exclude=/usr/share/doc/*
path-exclude=/usr/share/man/*
path-exclude=/usr/share/locale/*
EOF
printf '#!/bin/sh\nexit 101\n' > /usr/sbin/policy-rc.d
chmod 755 /usr/sbin/policy-rc.d
tr -d - < /proc/sys/kernel/random/uuid > /etc/machine-id

/usr/lib/apt/apt-helper download-file https://dl.google.com/linux/linux_signing_key.pub $KEY >/dev/null
echo "deb [arch=arm64 signed-by=$KEY] https://dl.google.com/linux/chrome-stable/deb/ stable main" > $LIST
apt-get -qq update
apt-get -qq install -y --no-install-recommends openbox xkb-data pulseaudio dbus google-chrome-stable >/dev/null
rm -f $LIST $KEY
apt-get clean

getent group inet >/dev/null || groupadd -g 3003 inet
id tab >/dev/null 2>&1 || useradd -m -u $APP_UID -s /bin/bash -G inet tab
