#!/usr/bin/env python3
"""Verify the distributable, not the sources/dev JAR, and emit a SHA-256 sidecar."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import zipfile


class InvalidJar(ValueError):
    pass


def require(condition, message):
    if not condition:
        raise InvalidJar(message)


def validate(path):
    with zipfile.ZipFile(path) as jar:
        require(jar.testzip() is None, "JAR CRC check failed")
        names = jar.namelist()
        require(len(names) == len(set(names)), "Duplicate archive entries")
        require("fabric.mod.json" in names, "Missing fabric.mod.json (not a mod JAR)")
        meta = json.loads(jar.read("fabric.mod.json"))
        require(meta.get("id") == "pepevisual", "Wrong mod ID")
        version = meta.get("version", "")
        require(version and "${" not in version, "Version placeholder was not expanded")
        require(meta.get("environment") == "client", "Expected a client-only mod")
        for entry in meta.get("entrypoints", {}).get("client", []):
            classname = entry if isinstance(entry, str) else entry["value"]
            require(classname.replace(".", "/") + ".class" in names, f"Missing entrypoint: {classname}")
        require(meta.get("entrypoints", {}).get("client"), "No client entrypoint")
        for config in meta.get("mixins", []):
            filename = config if isinstance(config, str) else config["config"]
            require(filename in names, f"Missing mixin configuration: {filename}")
            mixin = json.loads(jar.read(filename))
            prefix = mixin["package"].replace(".", "/") + "/"
            for classname in mixin.get("client", []) + mixin.get("mixins", []):
                require(prefix + classname.replace(".", "/") + ".class" in names,
                        f"Missing mixin class: {classname}")
        for nested in meta.get("jars", []):
            filename = nested["file"]
            require(filename in names, f"Missing bundled dependency: {filename}")
            with zipfile.ZipFile(io.BytesIO(jar.read(filename))) as dependency:
                require(dependency.testzip() is None, f"Corrupt bundled dependency: {filename}")
                require("fabric.mod.json" in dependency.namelist(), f"Not a Fabric dependency: {filename}")
        for name in names:
            if name.endswith(".class"):
                data = jar.read(name)
                require(data[:4] == b"\xca\xfe\xba\xbe", f"Invalid class file: {name}")
                require(int.from_bytes(data[6:8], "big") <= 65, f"Requires Java newer than 21: {name}")
        require(not any(n.endswith((".java", ".zip")) for n in names), "Sources/ZIP accidentally packaged")
        require(any(n.endswith(".ttf") for n in names), "Missing interface font")
        require("assets/pepevisual/texts/en.json" in names, "Missing translations")
        return version, len(meta.get("jars", []))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", nargs="?", default="build/distribution", type=Path)
    args = parser.parse_args()
    jars = list(args.directory.glob("*.jar"))
    require(len(jars) == 1, f"Expected exactly one installable JAR in {args.directory}, found {len(jars)}")
    jar = jars[0]
    require(not jar.name.endswith(("-sources.jar", "-dev.jar")), "Sources/dev JAR is not installable")
    version, nested = validate(jar)
    digest = hashlib.sha256(jar.read_bytes()).hexdigest()
    jar.with_suffix(".jar.sha256").write_text(f"{digest}  {jar.name}\n", encoding="utf-8")
    print(f"Verified {jar}: version {version}, {nested} bundled mods, {jar.stat().st_size:,} bytes")
    print(f"SHA256 {digest}")


if __name__ == "__main__":
    main()
