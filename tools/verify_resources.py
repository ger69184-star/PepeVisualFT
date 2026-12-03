#!/usr/bin/env python3
"""Offline source/resource consistency checks. Does not assert runtime Mixin compatibility."""
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/ru/visual/client"
RES = ROOT / "src/main/resources"


def load_json(path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            assert key not in result, f"Duplicate JSON key in {path}: {key}"
            result[key] = value
        return result
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique)


for path in RES.rglob("*"):
    if path.suffix in (".json", ".mcmeta"):
        load_json(path)

mixins = load_json(RES / "pepevisual.mixins.json")["client"]
assert len(mixins) == len(set(mixins)), "Duplicate mixin registration"
assert {p.stem for p in (JAVA / "mixin").glob("*.java")} == set(mixins), "Mixin registration mismatch"

for path in (RES / "assets/pepevisual/font").glob("*.json"):
    for provider in load_json(path)["providers"]:
        if provider["type"] == "ttf":
            namespace, name = provider["file"].split(":", 1)
            assert (RES / "assets" / namespace / "font" / name).is_file(), f"Missing font: {name}"

names = []
for path in (JAVA / "module/impl").glob("*.java"):
    match = re.search(r'super\("([^"\n]+)"', path.read_text(encoding="utf-8"))
    if match:
        names.append(match[1])
text = (JAVA / "module/impl/GraphicsTweak.java").read_text(encoding="utf-8")
names.extend(re.findall(r'new GraphicsTweak(?:<(?:Integer|Double)>|<>)\("([^"\n]+)"', text))
assert len(names) == len(set(names)), "Duplicate module name"
keys = {"key.pepevisual.bind." + re.sub("[^a-z0-9]", "", name.lower()) for name in names}
assert len(keys) == len(names), "Module key collision"
for language in ("en_us", "ru_ru"):
    data = load_json(RES / f"assets/pepevisual/lang/{language}.json")
    actual = {key for key in data if key.startswith("key.pepevisual.bind.")}
    assert keys == actual, f"Bindings out of date ({language}): {keys ^ actual}"

removed = {"DamageIndicators", "AimAlert", "TargetHighlight", "BrewReady", "LogoutSpots", "TotemPops"}
for name in removed:
    assert not (JAVA / f"module/impl/{name}.java").exists(), f"Removed module restored: {name}"
    assert name not in (JAVA / "module/ModuleManager.java").read_text(encoding="utf-8")

for path in JAVA.rglob("*.java"):
    for target in re.findall(r"import (ru\.visual\.client\.[\w.]+);", path.read_text(encoding="utf-8")):
        relative = target.removeprefix("ru.visual.client.").replace(".", "/") + ".java"
        assert (JAVA / relative).exists(), f"Missing internal import: {target}"

features = (ROOT / "FEATURES.md").read_text(encoding="utf-8")
for name in names:
    assert f"### {name}\n" in features, f"Undocumented module: {name}"
assert f"**{len(names)} карточек**" in features
assert not (RES / "assets/pepevisual/texts/en.json").read_bytes().endswith(b"\n"), "Translation format"
print(f"Resource checks passed: {len(names)} modules, {len(mixins)} mixins, both binding languages complete.")
