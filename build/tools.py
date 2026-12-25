"""Downloads the pinned build tools into tools/."""
import hashlib
import platform
import subprocess
import tarfile
import zipfile
from pathlib import Path

TOOLS = Path(__file__).resolve().parents[1] / "tools"
GOOGLE = "https://dl.google.com/android/maven2/com/android/tools"
CENTRAL = "https://repo1.maven.org/maven2"
TEMURIN = "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_{}_hotspot_21.0.13.1_2.tar.gz"
AAPT2 = GOOGLE + "/build/aapt2/9.5.3-16666295/aapt2-9.5.3-16666295-{}.jar"

JARS = {
    "android": (
        f"{CENTRAL}/org/robolectric/android-all/16-robolectric-13921718/android-all-16-robolectric-13921718.jar",
        "8b74a0a137330658d2f33f0dc715d42734f74ba8b2d7014fc2e95aa40d3f682d",
    ),
    "apksig": (
        f"{GOOGLE}/build/apksig/9.5.3/apksig-9.5.3.jar",
        "7ae2e5980c77d853e3513074ee7c822bbdcdcde1668889d17faa7fe8bc8aa821",
    ),
    "r8": (
        f"{GOOGLE}/r8/9.6.3/r8-9.6.3.jar",
        "1b6a1ae2e088c7821256c71e1e5df7b0d0b1e4ed397bede779bfe116754895ac",
    ),
}
MAC_AAPT2 = (AAPT2.format("osx"), "a43df4c45549e8a877a8d61b130ee255669eec8a36064f2fc8cd58206457f2a3")
LINUX_AAPT2 = (AAPT2.format("linux"), "fa1014cb1431622d292ef55ba870e75882ea19987bec541698b912f446a2d08f")
SYSTEMS = {
    ("Darwin", "arm64"): (
        MAC_AAPT2,
        (TEMURIN.format("aarch64_mac"), "48067f2b7c958ed104a9d8a5749be7d25220b0a356b4d2d1bcfaab3e16ad0b14"),
    ),
    ("Darwin", "x86_64"): (
        MAC_AAPT2,
        (TEMURIN.format("x64_mac"), "1b5eff1741bb83d32e2e19aade71452bb42e40f047c01d3e178d438304c9a26d"),
    ),
    ("Linux", "x86_64"): (
        LINUX_AAPT2,
        (TEMURIN.format("x64_linux"), "bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e"),
    ),
}


def system():
    try:
        return SYSTEMS[platform.system(), platform.machine()]
    except KeyError:
        raise SystemExit("needs macOS or x86-64 Linux") from None


def download(source, target):
    url, sha256 = source
    TOOLS.mkdir(exist_ok=True)
    partial = target.with_name(target.name + ".part")
    subprocess.run(["curl", "--fail", "--location", "--retry", "3", "--output", partial, url], check=True)
    with partial.open("rb") as file:
        if hashlib.file_digest(file, "sha256").hexdigest() != sha256:
            partial.unlink()
            raise SystemExit(f"wrong checksum: {url}")
    partial.rename(target)


def jar(name):
    path = TOOLS / f"{name}.jar"
    if not path.exists():
        download(JARS[name], path)
    return path


def aapt2():
    path = TOOLS / "aapt2"
    if not path.exists():
        archive = TOOLS / "aapt2.jar"
        download(system()[0], archive)
        with zipfile.ZipFile(archive) as z:
            z.extract("aapt2", TOOLS)
        path.chmod(0o755)
        archive.unlink()
    return path


def java_home():
    folder = TOOLS / "jdk"
    if not folder.exists():
        archive, unpacked = TOOLS / "jdk.tar.gz", TOOLS / "jdk.part"
        download(system()[1], archive)
        with tarfile.open(archive) as tar:
            tar.extractall(unpacked, filter="tar")
        next(unpacked.iterdir()).rename(folder)
        unpacked.rmdir()
        archive.unlink()
    mac = folder / "Contents" / "Home"
    return mac if mac.exists() else folder
