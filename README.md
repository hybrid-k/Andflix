# Andflix

English | [한국어](README.ko.md)

Watch Netflix in FHD on Widevine L3 Android devices using just one app.
It also blocks ads on the Standard with ads plan.

## Install

You need ARM64, Android 8 or later, and 2.5 GB of free space. Once installed, it uses about 1.5 GB.

1. Download the APK from the [releases page](https://github.com/hybrid-k/Andflix/releases) and install it.
   If Google Play Protect says **Unsafe app blocked**, open **More details** and tap **Install anyway**. The warning appears because the app targets an older version of Android, which it needs to run Debian.
2. Open Andflix and tap **Set up**. It installs Debian and Chrome, which takes a few minutes.

## Features

- **FHD (1080p)**: Plays videos in FHD with the third-party extension [New Netflix 1080p](https://chromewebstore.google.com/detail/new-netflix-1080p/mdlbikciddolbenfkgggdegphnhmnfcg), which is installed automatically. It could therefore be blocked at any time.
- **Ad blocking**: Removes ads with [NFAB](https://github.com/hybrid-k/NFAB), an extension I made that is installed along with the app.
- **Playback speed**: Brings back Netflix's own speed button, which is hidden in web browsers on ad-supported plans.
- **No root**: The menus run in WebView, and video is played by the CPU in proot. It may stutter on slow devices.
- **Reopens right away**: Leaving the app or swiping it away only pauses it. It turns off after 30 minutes.

You can turn FHD, ad blocking and the speed button on and off in the settings, which open with the <img src=".github/settings.svg" width="18" align="top" alt="settings"> button at the top.

## License

Andflix's code is under the [MIT License](LICENSE). The APK also contains these programs:

| Name | Version | License |
|---|---|---|
| [Termux:X11](https://github.com/termux/termux-x11/tree/9c566abe760ef2843403c058f538e3d5ac0a67b8) | 1.03.01 | GPL-3.0 |
| [PRoot](https://github.com/termux/proot/tree/v5.1.107.105) | 5.1.107.105 | GPL-2.0-or-later |
| [talloc](https://www.samba.org/ftp/talloc/talloc-2.6.0.tar.gz) | 2.6.0 | LGPL-3.0-or-later |
| [libandroid-shmem](https://github.com/termux/libandroid-shmem/tree/v0.7) | 0.7 | BSD-3-Clause |
| [XZ for Java](https://github.com/tukaani-project/xz-java/tree/v1.10) | 1.10 | 0BSD |
