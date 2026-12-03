"""Packaging regressions using tiny synthetic archives, no downloads needed."""
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

from verify_jar import InvalidJar, validate


class PackagingChecks(unittest.TestCase):
    def write_jar(self, directory, *, version="1.1.0", missing=None, nested=False, major=65):
        path = Path(directory) / "PepeVisual.jar"
        meta = {"id": "pepevisual", "version": version, "environment": "client",
                "entrypoints": {"client": ["ru.visual.client.VisualClient"]},
                "mixins": ["pepevisual.mixins.json"]}
        if nested:
            meta["jars"] = [{"file": "META-INF/jars/missing.jar"}]
        bytecode = b"\xca\xfe\xba\xbe\x00\x00" + major.to_bytes(2, "big")
        entries = {"fabric.mod.json": json.dumps(meta),
                   "ru/visual/client/VisualClient.class": bytecode,
                   "pepevisual.mixins.json": json.dumps({"package": "ru.visual.client.mixin", "client": ["TestMixin"]}),
                   "ru/visual/client/mixin/TestMixin.class": bytecode,
                   "assets/pepevisual/font/inter.ttf": b"font fixture",
                   "assets/pepevisual/texts/en.json": "{}"}
        entries.pop(missing, None)
        with zipfile.ZipFile(path, "w") as jar:
            for name, data in entries.items():
                jar.writestr(name, data)
        return path

    def test_valid(self):
        with tempfile.TemporaryDirectory() as directory:
            self.assertEqual(validate(self.write_jar(directory)), ("1.1.0", 0))

    def test_missing_files(self):
        for name in ("fabric.mod.json", "ru/visual/client/VisualClient.class", "pepevisual.mixins.json",
                     "ru/visual/client/mixin/TestMixin.class", "assets/pepevisual/font/inter.ttf",
                     "assets/pepevisual/texts/en.json"):
            with self.subTest(name=name), tempfile.TemporaryDirectory() as directory:
                with self.assertRaises(InvalidJar):
                    validate(self.write_jar(directory, missing=name))

    def test_unexpanded_version(self):
        with tempfile.TemporaryDirectory() as directory, self.assertRaises(InvalidJar):
            validate(self.write_jar(directory, version="${version}"))

    def test_missing_dependency(self):
        with tempfile.TemporaryDirectory() as directory, self.assertRaises(InvalidJar):
            validate(self.write_jar(directory, nested=True))

    def test_wrong_java(self):
        with tempfile.TemporaryDirectory() as directory, self.assertRaises(InvalidJar):
            validate(self.write_jar(directory, major=66))


if __name__ == "__main__":
    unittest.main()
