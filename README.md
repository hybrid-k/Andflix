# Andflix

English | [한국어](README.ko.md)

Watch Netflix in FHD on Widevine L3 Android devices using just one app.

## Install

You need ARM64, Android 8 or later, and 2.5 GB of free space. Once installed, it uses about 1.5 GB.

1. Download the APK from the [releases page](https://github.com/hybrid-k/Andflix/releases) and install it.
2. If your device is rooted, allow Andflix in your root app first. (optional)
3. Open Andflix and tap **Set up**. It installs Debian and Chrome, which takes a few minutes.

You can turn root access on or off at any time. Debian, Chrome and your sign-in stay as they are.
If root access is set up, it runs in chroot, so it is a little faster than on unrooted devices, where it runs in proot.

## Good to know

- Leaving the app or swiping it away only pauses it, so it reopens right away. It turns off after 30 minutes. To turn it off now, long-press the icon and tap **Turn off**.
- FHD works together with the third-party extension [New Netflix 1080p](https://chromewebstore.google.com/detail/new-netflix-1080p/mdlbikciddolbenfkgggdegphnhmnfcg), which is installed automatically. It could therefore be blocked at any time.
- Video is played by the CPU. It may stutter on slow devices.
