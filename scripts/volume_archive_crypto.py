"""Encrypt or decrypt a volume archive using a 32-byte local key."""
import argparse
import os
from pathlib import Path
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

def transform(source, target, key, decrypt):
    with source.open("rb") as src:
        if decrypt:
            if src.read(4) != b"XHV1":
                raise ValueError("Invalid archive")
            nonce = src.read(12)
            src.seek(-16, 2)
            end = src.tell()
            tag = src.read(16)
            src.seek(16)
            context = Cipher(algorithms.AES(key), modes.GCM(nonce, tag)).decryptor()
        else:
            nonce = os.urandom(12)
            context = Cipher(algorithms.AES(key), modes.GCM(nonce)).encryptor()
        temp = target.with_name(target.name + ".tmp")
        try:
            with temp.open("xb") as dst:
                if not decrypt:
                    dst.write(b"XHV1" + nonce)
                while True:
                    size = min(1024 * 1024, end - src.tell()) if decrypt else 1024 * 1024
                    if size <= 0:
                        break
                    chunk = src.read(size)
                    if not chunk:
                        break
                    dst.write(context.update(chunk))
                dst.write(context.finalize())
                if not decrypt:
                    dst.write(context.tag)
            temp.replace(target)
        finally:
            temp.unlink(missing_ok=True)

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["encrypt", "decrypt"])
    parser.add_argument("key", type=Path)
    parser.add_argument("source", type=Path)
    parser.add_argument("target", type=Path)
    args = parser.parse_args()
    key = args.key.read_bytes()
    if len(key) != 32:
        raise ValueError("Expected 32-byte key")
    transform(args.source, args.target, key, args.mode == "decrypt")
