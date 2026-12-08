#!/usr/bin/env python3
"""Verify Pack Up release artifacts without loading Minecraft (Python 3.11+)."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import tomllib
from zipfile import BadZipFile, ZipFile


def properties(path):
    """Read the UTF-8 Java Properties subset emitted by scaffold.py."""
    result = {}
    for line in re.split(r"\r\n|\n|\r", path.read_text(encoding="utf-8")):
        if not line.strip() or line.lstrip().startswith(("#", "!")):
            continue
        key, separator, value = line.partition("=")
        if not separator or (len(line) - len(line.rstrip("\\"))) % 2 == 1:
            raise ValueError(f"Unsupported property syntax in {path}: {key}")
        def decode(match):
            token = match[1]
            return chr(int(token[1:], 16)) if token.startswith("u") else {"n": "\n", "r": "\r", "t": "\t", "f": "\f"}.get(token, token)
        result[key.strip()] = re.sub(r"\\(u[0-9a-fA-F]{4}|.)", decode, value)
    return result


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify_jar(project, target, jar):
    shared = properties(project / "gradle.properties")
    local = properties(project / "platforms" / target / "gradle.properties")
    loader, minecraft = target.split("-", 1)
    java = int(local["platform_java"])
    common = project / "common/src/main"
    root = project / "platforms" / target / "src/main"
    package_root = "yagen/waitmydawn/pack_up"
    core_prefix = f"{package_root}/core/"
    with ZipFile(jar) as archive:
        entries = archive.namelist()
        require(len(entries) == len(set(entries)), f"Duplicate ZIP entries in {jar}")
        require(archive.testzip() is None, f"Corrupt ZIP entry in {jar}")
        require(archive.read("LICENSE.md") == (project / "LICENSE.md").read_bytes(), "Embedded license differs")
        for java_root, sources in (
            (common / "java", common / "java" / core_prefix),
            (root / "java", root / "java"),
        ):
            for path in sources.rglob("*.java"):
                relative = path.relative_to(java_root).with_suffix(".class").as_posix()
                require(relative in entries, f"Missing class {relative}")
        for relative in entries:
            if not relative.endswith(".class"):
                continue
            version = 17 if relative.startswith(core_prefix) else java
            bytecode = archive.read(relative)
            require(len(bytecode) >= 8 and bytecode[:4] == b"\xca\xfe\xba\xbe", f"Invalid class {relative}")
            require(struct.unpack(">H", bytecode[6:8])[0] <= version + 44, f"Bytecode target too new: {relative}")
        for path in (common / "resources").rglob("*"):
            if path.is_file():
                relative = path.relative_to(common / "resources").as_posix()
                require(archive.read(relative) == path.read_bytes(), f"Shared resource differs: {relative}")
        mixins = json.loads(archive.read("pack_up.mixins.json"))
        require(mixins == json.loads((root / "resources/pack_up.mixins.json").read_text(encoding="utf-8")),
                "Packaged mixin configuration differs")
        package = mixins["package"].replace(".", "/")
        for group in ("mixins", "client", "server"):
            for mixin in mixins.get(group, []):
                mixin_path = mixin.replace(".", "/")
                require(f"{package}/{mixin_path}.class" in entries, f"Missing mixin class: {mixin}")
        entrypoint = "NeoForgePackUp" if loader == "neoforge" else "PackUp"
        screen = "ExtractedLootScreen" if minecraft.startswith("26.") else "LootScreen"
        for required_class in (entrypoint, "Platform", f"client/{screen}", "menu/LootMenu", "storage/StackData"):
            require(f"{package_root}/{required_class}.class" in entries, f"Missing class: {required_class}")
        if loader == "fabric":
            metadata = json.loads(archive.read("fabric.mod.json"))
            for key, property_key in (("id", "mod_id"), ("version", "mod_version"), ("name", "mod_name"),
                                      ("description", "mod_description"), ("license", "mod_license")):
                require(metadata[key] == shared[property_key], f"Wrong Fabric metadata: {key}")
            require(metadata["authors"] == [shared["mod_authors"]], "Wrong Fabric authors")
            expected = {"minecraft": minecraft, "java": f">={java}", "fabricloader": ">=" + local["loader_version"],
                        "fabric-api": ">=" + local["fabric_api_version"]}
            require(all(metadata["depends"].get(k) == v for k, v in expected.items()), "Wrong Fabric dependency ranges")
            for side in ("main", "client"):
                for entrypoint in metadata["entrypoints"][side]:
                    require(entrypoint.replace(".", "/") + ".class" in entries, f"Missing {side} entrypoint")
            require("pack_up.mixins.json" in metadata["mixins"], "Fabric mixin config is unregistered")
        else:
            descriptor = "META-INF/neoforge.mods.toml" if loader == "neoforge" else "META-INF/mods.toml"
            metadata = tomllib.loads(archive.read(descriptor).decode("utf-8"))
            require(metadata["modLoader"] == "javafml", "Wrong FML mod loader")
            mod = next((m for m in metadata["mods"] if m["modId"] == shared["mod_id"]), None)
            require(mod is not None, "Missing FML mod descriptor")
            for key, property_key in (("version", "mod_version"), ("displayName", "mod_name"), ("description", "mod_description")):
                require(mod[key] == shared[property_key], f"Wrong FML metadata: {key}")
            require(metadata["license"] == shared["mod_license"], "Wrong FML license")
            require(metadata["loaderVersion"] == local["fml_range"], "Wrong FML language-loader range")
            dependencies = {value["modId"]: value for value in metadata["dependencies"][shared["mod_id"]]}
            require(dependencies["minecraft"]["versionRange"] == f"[{minecraft}]", "Wrong Minecraft compatibility range")
            require(dependencies[loader]["versionRange"] == local["loader_range"], "Wrong loader compatibility range")
            if loader == "forge":
                require(json.loads(archive.read("pack.mcmeta"))["pack"]["pack_format"] > 0, "Missing Forge resource-pack format")
                require(b"MixinConfigs: pack_up.mixins.json" in archive.read("META-INF/MANIFEST.MF"),
                        "Forge mixin config is unregistered")
                require(json.loads(archive.read(mixins["refmap"]))["mappings"], "Empty Forge refmap")
            else:
                require({"config": "pack_up.mixins.json"} in metadata["mixins"], "NeoForge mixin config is unregistered")
    return {"target": target, "jar": str(jar), "sha256": hashlib.sha256(jar.read_bytes()).hexdigest(), "status": "passed"}


def verify_project(project, targets=None, release=False):
    project = Path(project).resolve()
    matrix = json.loads((project / "gradle/platforms.json").read_text(encoding="utf-8"))
    available = {entry["directory"] for entry in matrix.values()}
    selected = available if targets is None else set(targets)
    require(bool(selected) and selected <= available, "Unknown or empty verification target selection")
    shared = properties(project / "gradle.properties")
    expected = {target: f"{shared['mod_id']}-{target}-{shared['mod_version']}.jar" for target in available}
    if release:
        actual = {path.name for path in (project / "build/libs").glob("*.jar")}
        require(actual == set(expected.values()), f"Root release set differs: expected {sorted(expected.values())}, got {sorted(actual)}")
    results = []
    for target in sorted(selected):
        jar = project / ("build/libs" if release else f"platforms/{target}/build/libs") / expected[target]
        results.append(verify_jar(project, target, jar))
        if release:
            original = project / "platforms" / target / "build/libs" / expected[target]
            require(jar.read_bytes() == original.read_bytes(), f"Root collection differs: {target}")
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project", type=Path, required=True)
    parser.add_argument("--target", action="append")
    parser.add_argument("--release", action="store_true", help="Verify exact root build/libs set and byte-for-byte collection")
    args = parser.parse_args()
    try:
        print(json.dumps(verify_project(args.project, args.target, args.release), indent=2))
    except (OSError, ValueError, KeyError, TypeError, BadZipFile) as error:
        parser.exit(1, f"Artifact verification failed: {error}\n")


if __name__ == "__main__":
    main()
