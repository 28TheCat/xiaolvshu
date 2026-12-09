"""Run the local Compose and MyBatis tools using the shared Spring credentials."""

import argparse
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile

try:
    import yaml
except ImportError:
    sys.exit("Install PyYAML once with: py -3 -m pip install PyYAML")


ROOT = Path(__file__).resolve().parents[1]
MODULES = {
    "auth": "auth",
    "user": "user/user-biz",
    "user-relation": "user-relation/user-relation-biz",
    "comment": "comment/comment-biz",
}
COMPOSE_KEYS = (
    "MYSQL_ROOT_PASSWORD", "MYSQL_DATABASE", "CANAL_DB_PASSWORD", "REDIS_PASSWORD",
    "MINIO_ROOT_USER", "MINIO_ROOT_PASSWORD",
    "NACOS_AUTH_TOKEN", "NACOS_AUTH_IDENTITY_KEY", "NACOS_AUTH_IDENTITY_VALUE",
    "POSTGRES_PASSWORD", "USERS_DB_PASSWORD", "NOTES_DB_PASSWORD",
)


def read_credentials():
    path = ROOT / "config/credentials.local.yml"
    if not path.is_file():
        raise ValueError("Copy config/credentials.example.yml to config/credentials.local.yml and fill it in.")
    try:
        values = yaml.safe_load(path.read_text(encoding="utf-8-sig"))
    except yaml.YAMLError as error:
        line = getattr(error, "problem_mark", None)
        where = f" at line {line.line + 1}" if line else ""
        raise ValueError(f"Invalid YAML{where} in config/credentials.local.yml.") from None

    if not isinstance(values, dict):
        raise ValueError("config/credentials.local.yml must contain a YAML mapping.")
    values.pop("spring.config.activate.on-profile", None)
    for key, value in values.items():
        if not isinstance(key, str) or not re.fullmatch("[A-Z][A-Z0-9_]*", key):
            raise ValueError("Credential keys must use uppercase letters, numbers and underscores.")
        if not isinstance(value, str) or "\0" in value:
            raise ValueError(f"Use a quoted YAML string for {key}.")
    return values


def run_compose(values, arguments):
    environment = os.environ.copy()
    for key in COMPOSE_KEYS:
        if key in values:
            environment.setdefault(key, values[key])
    return subprocess.call(["docker", "compose", *arguments], cwd=ROOT, env=environment)


def java_property_value(value):
    # Properties.load reads ISO-8859-1 and Unicode escapes.
    encoded = value.encode("utf-16-be")
    return "".join(
        f"\\u{encoded[i:i + 2].hex()}" for i in range(0, len(encoded), 2)
    )


def run_generator(values, module):
    def value(*keys, default=""):
        for key in keys:
            if key in os.environ:
                return os.environ[key]
            if key in values:
                return values[key]
        return default

    prefix = {"user": "USER_", "comment": "COMMENT_"}.get(module)

    def database_value(suffix, *fallback, default=""):
        keys = (f"{prefix}DB_{suffix}",) if prefix else ()
        return value(*keys, f"DB_{suffix}", *fallback, default=default)

    properties = {
        "url": database_value("URL", "AUTH_DB_URL"),
        "username": database_value("USERNAME", default="root"),
        "password": database_value("PASSWORD", "MYSQL_ROOT_PASSWORD"),
    }
    if not all(properties.values()):
        raise ValueError(f"Set the MySQL URL, username and password for {module} in config/credentials.local.yml.")

    with tempfile.TemporaryDirectory(prefix="xiaohongshu-mybatis-") as directory:
        path = Path(directory, "database.properties")
        path.write_text(
            "".join(f"generator.db.{key}={java_property_value(val)}\n" for key, val in properties.items()),
            encoding="ascii",
        )
        return subprocess.call(
            ["mvn.cmd" if os.name == "nt" else "mvn",
             f"-Dxhs.generator.properties={path.as_uri()}",
             "mybatis-generator:generate"],
            cwd=ROOT / "backend" / MODULES[module],
        )


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("compose", help="pass arguments through to Docker Compose")
    generate = commands.add_parser("generate", help="run the Maven MyBatis Generator plugin")
    generate.add_argument("module", choices=MODULES)

    # Compose options belong to Docker, including options preceding its subcommand.
    if sys.argv[1:2] == ["compose"] and len(sys.argv) > 2:
        return run_compose(read_credentials(), sys.argv[2:])

    args = parser.parse_args()
    if args.command == "compose":
        parser.error("supply a Docker Compose command, for example: dev.ps1 compose up -d")
    return run_generator(read_credentials(), args.module)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError) as error:
        sys.exit(str(error))
