"""Finds the signing keys in private/keys and creates the missing ones."""
import secrets
import subprocess
from pathlib import Path

import tools

KEYS = Path(__file__).resolve().parents[1] / "private" / "keys"


def create(path, *command):
    path.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(command, check=True)
    path.chmod(0o600)


def app():
    """The key store and its password file. Updates only install over an app signed with the same key."""
    store, password = KEYS / "release.p12", KEYS / "release.pass"
    if not password.exists() and not store.exists():
        password.parent.mkdir(parents=True, exist_ok=True)
        password.touch(mode=0o600)
        password.write_text(secrets.token_hex(24) + "\n")
    if not store.exists():
        create(store, tools.java_home() / "bin" / "keytool", "-genkeypair", "-alias", "release", "-dname", "CN=Andflix",
               "-keyalg", "RSA", "-keysize", "4096", "-validity", "10000", "-storetype", "PKCS12",
               "-keystore", store, "-storepass:file", password)
    return store, password


def extension(name):
    """Chrome derives an extension's ID from its key."""
    key = KEYS / "extension" / f"{name}.pem"
    if not key.exists():
        create(key, "openssl", "genrsa", "-out", key, "2048")
    return key
