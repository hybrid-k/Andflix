"""Builds release/Andflix.apk. Usage: python3 build/build.py"""
import shutil
import subprocess
import zipfile
from pathlib import Path

import embed
import extension
import icons
import keys
import tools

VERSION = "1.25"
CODE = 53
TARGET_SDK = 28  # the newest whose sandbox lets apps run programs from their own folder; Chrome shares that sandbox

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src"
STUBS = ROOT / "build" / "stubs"
APP_ID = "app.andflix"
APP_NAME = "Andflix"
WORK = ROOT / "build" / "work"

JAVA_HOME = tools.java_home()
ANDROID_JAR = tools.jar("android")
APKSIG_JAR = tools.jar("apksig")
R8_JAR = tools.jar("r8")
AAPT2 = tools.aapt2()
JAVA = SRC / "android" / "java"
XZ_JAR = SRC / "android" / "lib" / "xz-1.10.jar"
PROOT = SRC / "linux" / "lib"
X11_APK = next(SRC.glob("android/lib/termux-x11-*.apk"))
PROOT_LIBS = {
    "proot": "libproot.so",
    "loader": "libproot-loader.so",
    "libtalloc.so": "libtalloc.so",
    "libandroid-shmem.so": "libandroid-shmem.so",
}


def sh(*command):
    subprocess.run([str(part) for part in command], check=True)


def javac(out, *args):
    out.mkdir(parents=True)
    sh(JAVA_HOME / "bin" / "javac", "-nowarn", "-Xlint:-options", "-d", out, *args)


def fill(source, target, app_id, app_name):
    target.write_text(source.read_text().replace("@APP_ID@", app_id).replace("@APP_NAME@", app_name))
    return target


def build_manifest(work, app_id, app_name):
    ids, apk = work / "ids.zip", work / "manifest.apk"
    manifest = fill(SRC / "android" / "AndroidManifest.xml", work / "AndroidManifest.xml", app_id, app_name)
    stable_ids = fill(STUBS / "ids.txt", work / "ids.txt", app_id, app_name)
    sh(AAPT2, "compile", "--dir", STUBS / "res", "-o", ids)
    sh(AAPT2, "link", "--stable-ids", stable_ids, "-I", ANDROID_JAR, "--manifest", manifest,
       "--min-sdk-version", 26, "--target-sdk-version", TARGET_SDK, "--version-code", CODE, "--version-name", VERSION, "-o", apk, ids)
    with zipfile.ZipFile(apk) as z:
        return z.read("AndroidManifest.xml")


def java_files(folders):
    """A file in a later folder replaces the one with the same path in an earlier folder."""
    return {path.relative_to(folder): path for folder in folders for path in folder.rglob("*.java")}.values()


def build_code(work, app_id, java):
    api, classes, dex, x11_dex = work / "x11-api", work / "classes", work / "dex", work / "x11.dex"
    x11_dex.write_bytes(embed.renamed_dex(X11_APK, app_id))
    javac(api, "--release", "11", "-cp", ANDROID_JAR, *STUBS.glob("x11-api/**/*.java"))
    javac(classes, "--release", "11", "-cp", f"{ANDROID_JAR}:{api}:{XZ_JAR}", *java_files(java))
    jar = work / "classes.jar"
    sh(JAVA_HOME / "bin" / "jar", "cf", jar, "-C", classes, ".")
    dex.mkdir()
    sh(JAVA_HOME / "bin" / "java", "-cp", R8_JAR, "com.android.tools.r8.D8", "--release", "--min-api", 26,
       "--lib", ANDROID_JAR, "--lib", JAVA_HOME, "--classpath", api, "--output", dex, jar, XZ_JAR, x11_dex)
    return {path.name: path.read_bytes() for path in dex.glob("*.dex")}


def script_files():
    scripts = (path for path in (SRC / "linux").rglob("*") if path.is_file() and path.parent != PROOT and path.name[0] != ".")
    files = {f"assets/linux/{path.name}": path.read_bytes() for path in scripts}
    files["assets/menus.js"] = (SRC / "android" / "assets" / "menus.js").read_bytes()
    generated = extension.build(SRC / "extension")
    return files | {f"assets/linux/{name}": data for name, data in generated.items()}


def native_files():
    files = {f"lib/arm64-v8a/{target}": (PROOT / name).read_bytes() for name, target in PROOT_LIBS.items()}
    # Android only installs files named lib*.so, so proot has to look for talloc without the ".2".
    proot = "lib/arm64-v8a/libproot.so"
    files[proot] = files[proot].replace(b"libtalloc.so.2\0", b"libtalloc.so\0\0\0")
    return files


def sign(unsigned, apk):
    signer = WORK / "signer"
    if not signer.exists():
        javac(signer, "-cp", APKSIG_JAR, ROOT / "build" / "Sign.java")
    sh(JAVA_HOME / "bin" / "java", "-cp", f"{APKSIG_JAR}:{signer}", "Sign", unsigned, apk, *keys.app())


def build_files(app_id=APP_ID, app_name=APP_NAME, java=(JAVA,)):
    work = WORK / app_id
    work.mkdir()
    return {
        "AndroidManifest.xml": build_manifest(work, app_id, app_name),
        **build_code(work, app_id, java),
        **script_files(),
        **native_files(),
    }


def build_apk(files, apk, icon=icons.FACE):
    unsigned = WORK / "unsigned.zip"
    embed.write_apk(X11_APK, unsigned, files, icon)
    sign(unsigned, apk)
    print(apk.relative_to(ROOT))


def clean(folder):
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir()


def main():
    clean(WORK)
    clean(ROOT / "release")
    build_apk(build_files(), ROOT / "release" / f"{APP_NAME}.apk")
    shutil.rmtree(WORK)


if __name__ == "__main__":
    main()
