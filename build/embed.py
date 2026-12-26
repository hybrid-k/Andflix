"""Embeds the official Termux:X11 build: its code and resources under this app's ID, name and icon, without its notification."""
import hashlib
import struct
import zipfile
import zlib

import icons

APP_NAME = "Andflix"
X11_ID = "com.termux.x11"
X11_NAME = "Termux:X11"
SHA256 = "88e95cb24be9f36d20b6a9c1a991c446d0b8ef66e8f01252cf3e2cac38a6dda7"
DATE = (1981, 1, 1, 1, 1, 0)

# Where this build creates its notification channel and shows its notification. Android asks for permission because of them.
NOTIFICATION_CALLS = {679512: "6e2041013100", 717050: "6e3044015108", 717136: "6e3044012100"}
# It also asks by itself, unless it already has the permission. It always has this one.
NOTIFY, ALWAYS_ALLOWED = "android.permission.POST_NOTIFICATIONS", "android.permission.INTERNET"


def uleb128(number):
    out = bytearray()
    while number > 127:
        out.append(number & 127 | 128)
        number >>= 7
    out.append(number)
    return bytes(out)


def read_string(dex, offset):
    while dex[offset] & 128:
        offset += 1
    return bytes(dex[offset + 1:dex.index(0, offset + 1)]).decode("utf-8", "replace")


def renamed_dex(apk, app_id):
    """Points the ID and name strings at new ones appended to the file. D8 sorts the string table again afterwards."""
    data = apk.read_bytes()
    if hashlib.sha256(data).hexdigest() != SHA256:
        raise SystemExit(f"{apk.name} is not the expected build")
    with zipfile.ZipFile(apk) as z:
        dex = bytearray(z.read("classes.dex"))
    remove_calls(dex)
    names = {X11_ID: app_id, X11_NAME: APP_NAME, NOTIFY: ALWAYS_ALLOWED}
    count, table = struct.unpack_from("<II", dex, 0x38)
    for entry in range(table, table + 4 * count, 4):
        new = names.pop(read_string(dex, *struct.unpack_from("<I", dex, entry)), None)
        if new:
            struct.pack_into("<I", dex, entry, len(dex))
            dex += uleb128(len(new)) + new.encode() + b"\0"
    if names:
        raise SystemExit(f"not found in classes.dex: {names}")
    return fix_header(dex)


def remove_calls(dex):
    for offset, call in NOTIFICATION_CALLS.items():
        call = bytes.fromhex(call)
        if dex[offset:offset + len(call)] != call:
            raise SystemExit(f"no notification call at {offset}")
        dex[offset:offset + len(call)] = bytes(len(call))


def fix_header(dex):
    dex += bytes(-len(dex) % 4)
    data_offset, = struct.unpack_from("<I", dex, 0x6C)
    struct.pack_into("<I", dex, 0x20, len(dex))
    struct.pack_into("<I", dex, 0x68, len(dex) - data_offset)
    dex[12:32] = hashlib.sha1(dex[32:]).digest()
    struct.pack_into("<I", dex, 8, zlib.adler32(bytes(dex[12:])))
    return bytes(dex)


def renamed_resources(data):
    def entry(name):
        return bytes([len(name)] * 2) + name.encode() + b"\0"

    old = entry(X11_NAME)
    if old not in data:
        raise SystemExit("app name not found in resources.arsc")
    return data.replace(old, entry(APP_NAME).ljust(len(old), b"\0"))


def is_kept(name):
    if name in ("classes.dex", "AndroidManifest.xml") or name.startswith(("META-INF/", "assets/dexopt/")):
        return False
    return not name.startswith("lib/") or name.startswith("lib/arm64-v8a/")


def write_apk(x11_apk, target, files, icon):
    images = icons.render(icon)
    with zipfile.ZipFile(x11_apk) as source, zipfile.ZipFile(target, "w") as out:
        for item in filter(lambda item: is_kept(item.filename), source.infolist()):
            data = images.pop(item.filename, None) or source.read(item)
            if item.filename == "resources.arsc":
                data = renamed_resources(data)
            out.writestr(zipfile.ZipInfo(item.filename, DATE), data, item.compress_type)
        for name, data in files.items():
            stored = name.startswith("lib/")
            out.writestr(zipfile.ZipInfo(name, DATE), data, zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED)
    if images:
        raise SystemExit(f"icons not found in Termux:X11: {list(images)}")
