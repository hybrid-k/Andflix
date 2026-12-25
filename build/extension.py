"""Packs the extensions as signed CRX3 files and writes the Chrome policy that installs them."""
import hashlib
import io
import json
import struct
import subprocess
import zipfile

import keys

APP_DIR = "file:///opt/andflix"
UPDATE_URL = f"{APP_DIR}/update.xml"
DATE = (1981, 1, 1, 0, 0, 0)
MAIN = "andflix"  # always on, because the app needs it; the user can turn off the others
STORE_EXTENSION = "mdlbikciddolbenfkgggdegphnhmnfcg"  # New Netflix 1080p


def openssl(*args, data=None):
    return subprocess.run(["openssl", *map(str, args)], input=data, capture_output=True, check=True).stdout


def pack(folder, manifest):
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w") as z:
        for path in sorted(p for p in folder.rglob("*") if p.is_file() and p.name[0] != "."):
            name = str(path.relative_to(folder))
            data = json.dumps({**manifest, "update_url": UPDATE_URL}).encode() if name == "manifest.json" else path.read_bytes()
            z.writestr(zipfile.ZipInfo(name, DATE), data, zipfile.ZIP_DEFLATED)
    return out.getvalue()


def field(number, data):
    """One length-delimited protobuf field."""
    def varint(value):
        return bytes([value]) if value < 128 else bytes([value & 127 | 128]) + varint(value >> 7)

    return varint(number << 3 | 2) + varint(len(data)) + data


def sign(archive, key, public, raw_id):
    signed_data = field(1, raw_id)
    message = b"CRX3 SignedData\0" + struct.pack("<I", len(signed_data)) + signed_data + archive
    proof = field(1, public) + field(2, openssl("dgst", "-sha256", "-sign", key, data=message))
    header = field(2, proof) + field(10000, signed_data)
    return b"Cr24" + struct.pack("<II", 3, len(header)) + header + archive


class Extension:
    def __init__(self, folder):
        key = keys.extension(folder.name)
        manifest = json.loads((folder / "manifest.json").read_text())
        public = openssl("pkey", "-in", key, "-pubout", "-outform", "DER")
        raw_id = hashlib.sha256(public).digest()[:16]
        self.name = folder.name
        self.version = manifest["version"]
        self.id = "".join(chr(ord("a") + int(digit, 16)) for digit in raw_id.hex())
        self.crx = sign(pack(folder, manifest), key, public, raw_id)

    def policy(self):
        return {
            "installation_mode": "force_installed" if self.name == MAIN else "normal_installed",
            "minimum_version_required": self.version,
            "override_update_url": True,
            "update_url": UPDATE_URL,
        }

    def update(self):
        codebase = f"{APP_DIR}/{self.name}.crx"
        return f"<app appid='{self.id}'><updatecheck codebase='{codebase}' version='{self.version}' /></app>"


def policy(base, extensions):
    base["ExtensionSettings"] |= {extension.id: extension.policy() for extension in extensions}
    return base


def update_xml(extensions):
    apps = "".join(extension.update() for extension in extensions)
    return ("<?xml version='1.0' encoding='UTF-8'?>\n"
            f"<gupdate xmlns='http://www.google.com/update2/response' protocol='2.0'>{apps}</gupdate>\n")


def native_host(extension):
    """Lets the extension start src/linux/debian/keyboard-host, which connects it to the Android app."""
    return {
        "name": "app.andflix.keyboard",
        "description": "Andflix keyboard link",
        "path": "/opt/andflix/keyboard-host",
        "type": "stdio",
        "allowed_origins": [f"chrome-extension://{extension.id}/"],
    }


def build(folder):
    """Packs every subfolder that has a manifest.json: andflix, adblocker."""
    extensions = [Extension(path.parent) for path in sorted(folder.glob("*/manifest.json"))]
    main = next(extension for extension in extensions if extension.name == MAIN)
    installed = [f"{extension.id}/{extension.version}" for extension in extensions] + [f"{STORE_EXTENSION}/*"]
    base = json.loads((folder / "policy.json").read_text())
    return {
        **{f"{extension.name}.crx": extension.crx for extension in extensions},
        "update.xml": update_xml(extensions).encode(),
        "policy.json": json.dumps(policy(base, extensions), indent=2).encode(),
        "native.json": json.dumps(native_host(main), indent=2).encode(),
        "extension.sh": f"EXTENSIONS='{' '.join(installed)}'\n".encode(),
    }
