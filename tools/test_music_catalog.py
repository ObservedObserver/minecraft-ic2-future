"""Import regressions use a generated tone, never a track in the production catalogue."""
import argparse
import copy
import json
from pathlib import Path
import subprocess
import tempfile
import unittest

import music_catalog as music


class CatalogueTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="music-test-")
        self.root = Path(self.temp.name)
        (self.root / "catalog").mkdir()
        self.base = json.loads((music.PROJECT / "catalog/catalog.json").read_text())
        self.base["tracks"] = []
        (self.root / "catalog/catalog.json").write_bytes(music.json_bytes(self.base))

    def tearDown(self):
        self.temp.cleanup()

    def args(self, **kwargs):
        values = dict(project=self.root, id="test_tone", title="测试曲", artist="Synthetic fixture",
                      audio=self.root / "source.mp3", tier=1, tickets=None)
        values.update(kwargs)
        return argparse.Namespace(**values)

    def tone(self):
        subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-f", "lavfi", "-i",
                        "sine=frequency=440:duration=0.2", "-ac", "2", str(self.root / "source.mp3")], check=True)

    def test_empty_build(self):
        self.assertEqual(music.build(self.root), 0)
        self.assertEqual(music.build(self.root, True), 0)

    def test_mp3_import(self):
        self.tone()
        music.import_audio(self.args())
        self.assertEqual(music.build(self.root, True), 1)
        catalog = json.loads((self.root / "catalog/catalog.json").read_text())
        self.assertEqual(catalog["tracks"][0]["tickets"], 1)
        self.assertGreater(catalog["tracks"][0]["duration_seconds"], 0)
        sounds = json.loads((self.root / "src/generated/resources/assets/music/sounds.json").read_text())
        self.assertTrue(sounds["record.test_tone"]["sounds"][0]["stream"])
        with self.assertRaisesRegex(ValueError, "already exists"):
            music.import_audio(self.args())

    def test_higher_tier_requires_explicit_price(self):
        with self.assertRaises(ValueError):
            music.import_audio(self.args(tier=2))
        with self.assertRaises(ValueError):
            music.import_audio(self.args(tier=2, tickets=1))
        with self.assertRaises(ValueError):
            music.import_audio(self.args(tickets=2))

    def test_higher_tier_import(self):
        self.tone()
        music.import_audio(self.args(tier=3, tickets=6))
        t = json.loads((self.root / "catalog/catalog.json").read_text())["tracks"][0]
        self.assertEqual((t["tier"], t["tickets"]), (3, 6))

    def test_invalid_id(self):
        for invalid in ["../outside", "song/name", "UPPER", "", "a"*65]:
            with self.assertRaises(ValueError):
                music.import_audio(self.args(id=invalid))

    def test_missing_audio_does_not_modify_catalog(self):
        before = (self.root / "catalog/catalog.json").read_bytes()
        with self.assertRaises(subprocess.CalledProcessError):
            music.import_audio(self.args())
        self.assertEqual(before, (self.root / "catalog/catalog.json").read_bytes())
        self.assertFalse((self.root / "catalog/audio/test_tone.ogg").exists())

    def test_checksum_and_stale_resources(self):
        self.tone()
        music.import_audio(self.args())
        target = self.root / "src/generated/resources/assets/music/sounds.json"
        target.write_text('{}')
        with self.assertRaisesRegex(ValueError, "stale"):
            music.build(self.root, True)
        music.build(self.root)
        audio = self.root / "catalog/audio/test_tone.ogg"
        audio.write_bytes(audio.read_bytes() + b'x')
        with self.assertRaisesRegex(ValueError, "checksum"):
            music.build(self.root)

    def test_invalid_prices(self):
        for value in [0, 65, True, 1.5]:
            with self.assertRaises(ValueError):
                music.import_audio(self.args(tickets=value))
        c = copy.deepcopy(self.base)
        c['economy']['emeralds_per_ticket'] = 32
        with self.assertRaises(ValueError):
            music.validate(c, self.root)


if __name__ == '__main__':
    unittest.main()
