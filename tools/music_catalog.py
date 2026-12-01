#!/usr/bin/env python3
"""Validate/build the music catalogue, or import audio as mono OGG Vorbis."""
import argparse
import hashlib
import json
import math
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from music_assets import resources as art_resources, disc_texture

ROOT = Path(__file__).resolve().parents[1]
PROJECT = ROOT / "mods/music"
ID = re.compile(r"[a-z][a-z0-9_]{0,63}\Z")


def json_bytes(value):
    return (json.dumps(value, ensure_ascii=False, indent=2) + "\n").encode()


def integer(value, low, high, label):
    if type(value) is not int or not low <= value <= high:
        raise ValueError(f"{label} must be an integer in {low}..{high}")


def validate(catalog, project):
    if catalog.get("schema") != 1:
        raise ValueError("Unsupported catalogue schema")
    e = catalog["economy"]
    if e["emeralds_per_ticket"] != 64:
        raise ValueError("Ticket price is fixed at 64 emeralds")
    for key in ["ticket_xp", "ticket_stock", "equipment_xp", "equipment_stock", "disc_stock", "disc_xp"]:
        integer(e[key], 1, 1000, key)
    for key in ["jukebox_emeralds", "note_block_emeralds"]:
        integer(e[key], 1, 64, key)
    seen = set()
    for t in catalog["tracks"]:
        if not isinstance(t.get("id"), str) or not ID.fullmatch(t["id"]) or t["id"] in seen:
            raise ValueError("Invalid or duplicate track ID")
        seen.add(t["id"])
        for field in ["title", "artist"]:
            if not isinstance(t.get(field), str) or not t[field].strip() or len(t[field]) > 200:
                raise ValueError(f"{t['id']}: missing/overlong {field}")
        integer(t["tier"], 1, 100, "tier")
        integer(t["tickets"], 1, 64, "tickets")
        if (t["tier"] == 1 and t["tickets"] != 1) or (t["tier"] > 1 and t["tickets"] <= 1):
            raise ValueError("Tier 1 costs one ticket; higher tiers must cost more than one")
        duration = t["duration_seconds"]
        if isinstance(duration, bool) or not isinstance(duration, (int, float)) or not math.isfinite(duration) or duration <= 0:
            raise ValueError("Invalid track duration")
        audio = project / "catalog/audio" / (t["id"] + ".ogg")
        data = audio.read_bytes()
        if not data.startswith(b"OggS") or b"\x01vorbis" not in data[:256]:
            raise ValueError(f"{audio}: expected OGG Vorbis, not renamed MP3/Opus")
        # Vorbis identification header: signature, version, channel count.
        pos = data.index(b"\x01vorbis")
        if data[pos + 11] != 1:
            raise ValueError(f"{audio}: positional records require mono audio")
        if hashlib.sha256(data).hexdigest() != t["sha256"]:
            raise ValueError(f"{audio}: checksum changed; reimport audio")
    return catalog


def resources(catalog, project):
    output = art_resources()
    def put(path, value):
        output[path] = json_bytes(value)
    put("music_catalog.json", catalog)
    zh = {"item.music.live_ticket": "演唱会门票", "block.music.record_cabinet": "唱片柜",
          "entity.music.villager.record_merchant": "唱片商", "itemGroup.music": "演唱会唱片"}
    en = {"item.music.live_ticket": "Live Ticket", "block.music.record_cabinet": "Record Cabinet",
          "entity.music.villager.record_merchant": "Record Merchant", "itemGroup.music": "Live Ticket Records"}
    def item(name, texture):
        put(f"assets/music/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"music:item/{name}"}})
        put(f"assets/music/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})
    item("live_ticket", "music:item/live_ticket")
    put("assets/music/blockstates/record_cabinet.json", {"variants": {
        "facing="+direction: {"model": "music:block/record_cabinet", "y": angle}
        for direction, angle in [("north",0),("east",90),("south",180),("west",270)]}})
    put("assets/music/models/block/record_cabinet.json", {"parent": "minecraft:block/cube", "textures": {
        "north": "music:block/cabinet_front", "south": "music:block/cabinet_back",
        "east": "music:block/cabinet_side", "west": "music:block/cabinet_side",
        "up": "music:block/cabinet_top", "down": "music:block/cabinet_back", "particle": "music:block/cabinet_side"}})
    put("assets/music/models/item/record_cabinet.json", {"parent": "music:block/record_cabinet"})
    put("assets/music/items/record_cabinet.json", {"model": {"type": "minecraft:model", "model": "music:item/record_cabinet"}})
    put("data/minecraft/tags/point_of_interest_type/acquirable_job_site.json", {"replace": False, "values": ["music:record_cabinet"]})
    put("data/minecraft/tags/block/mineable/axe.json", {"replace": False, "values": ["music:record_cabinet"]})
    put("data/music/recipe/record_cabinet.json", {"type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["PPP", "PNP", "PPP"], "key": {"P": "#minecraft:planks", "N": "minecraft:note_block"},
        "result": {"id": "music:record_cabinet", "count": 1}})
    put("data/music/advancement/recipes/record_cabinet.json", {"parent": "minecraft:recipes/root",
        "criteria": {"planks": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "#minecraft:planks"}]}},
            "note_block": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": ["minecraft:note_block"]}]}},
            "recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": ["music:record_cabinet"]}}},
        "requirements": [["planks", "note_block", "recipe"]], "rewards": {"recipes": ["music:record_cabinet"]}})
    put("data/music/loot_table/blocks/record_cabinet.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "music:record_cabinet"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    sounds = {}
    for t in catalog["tracks"]:
        name = "disc_" + t["id"]
        zh[f"item.music.{name}"] = f"唱片 · {t['title']} · {t['tier']}级"
        en[f"item.music.{name}"] = f"Music Disc · {t['title']} · Tier {t['tier']}"
        key = f"jukebox_song.music.{t['id']}"
        zh[key] = en[key] = f"{t['artist']} - {t['title']}"
        item(name, disc_texture(t["tier"]))
        sounds["record." + t["id"]] = {"sounds": [{"name": "music:records/" + t["id"], "stream": True}]}
        put(f"data/music/jukebox_song/{t['id']}.json", {"sound_event": "music:record." + t["id"],
            "description": {"translate": key}, "length_in_seconds": t["duration_seconds"], "comparator_output": 1})
        output[f"assets/music/sounds/records/{t['id']}.ogg"] = (project / "catalog/audio" / (t["id"] + ".ogg")).read_bytes()
    put("assets/music/sounds.json", sounds)
    put("assets/music/lang/zh_cn.json", zh)
    put("assets/music/lang/en_us.json", en)
    return output


def build(project=PROJECT, check=False):
    catalog = validate(json.loads((project / "catalog/catalog.json").read_text()), project)
    expected = resources(catalog, project)
    target = project / "src/generated/resources"
    actual = {p.relative_to(target).as_posix(): p.read_bytes() for p in target.rglob('*') if p.is_file()}
    if check:
        if actual != expected:
            changed = sorted(k for k in actual.keys() | expected.keys() if actual.get(k) != expected.get(k))
            raise ValueError("Generated resources stale: " + ", ".join(changed))
    else:
        for name, data in expected.items():
            path = target / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
        for name in actual.keys() - expected.keys():
            (target / name).unlink()
    return len(catalog["tracks"])


def import_audio(args):
    if not ID.fullmatch(args.id):
        raise ValueError("ID must use lowercase letters, digits and underscores, starting with a letter")
    project = args.project.resolve()
    manifest = project / "catalog/catalog.json"
    catalog = json.loads(manifest.read_text())
    if any(t["id"] == args.id for t in catalog["tracks"]):
        raise ValueError("Track ID already exists; import refuses to overwrite an existing record")
    integer(args.tier, 1, 100, "tier")
    tickets = args.tickets if args.tickets is not None else (1 if args.tier == 1 else None)
    integer(tickets, 1, 64, "tickets; specify --tickets for higher tiers")
    if (args.tier == 1 and tickets != 1) or (args.tier > 1 and tickets <= 1):
        raise ValueError("Tier 1 costs one ticket; higher tiers need more than one")
    # Convert and validate in a staging catalogue before changing the real catalogue.
    with tempfile.TemporaryDirectory(prefix="music-import-") as tmp:
        stage = Path(tmp)
        shutil.copytree(project / "catalog", stage / "catalog")
        audio = stage / "catalog/audio" / (args.id + ".ogg")
        audio.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-i", str(args.audio.resolve()), "-map", "0:a:0",
                        "-vn", "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", str(audio)], check=True)
        probe = json.loads(subprocess.check_output(["ffprobe", "-v", "error", "-show_entries", "format=duration:stream=codec_name,channels", "-of", "json", str(audio)]))
        if len(probe["streams"]) != 1 or probe["streams"][0] != {"codec_name": "vorbis", "channels": 1}:
            raise ValueError("Audio conversion did not produce mono Vorbis")
        catalog["tracks"].append({"id": args.id, "title": args.title, "artist": args.artist, "tier": args.tier,
            "tickets": tickets, "duration_seconds": float(probe["format"]["duration"]), "sha256": hashlib.sha256(audio.read_bytes()).hexdigest()})
        (stage / "catalog/catalog.json").write_bytes(json_bytes(catalog))
        build(stage)
        dest = project / "catalog/audio" / audio.name
        dest.parent.mkdir(parents=True, exist_ok=True)
        if dest.exists():
            raise ValueError("Audio path already exists; refusing overwrite")
        shutil.copyfile(audio, dest)
        manifest.write_bytes(json_bytes(catalog))
    build(project)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    for name in ["build", "check"]:
        p = sub.add_parser(name)
        p.add_argument("--project", type=Path, default=PROJECT)
    p = sub.add_parser("import")
    p.add_argument("--project", type=Path, default=PROJECT)
    for field in ["id", "title", "artist"]:
        p.add_argument("--" + field, required=True)
    p.add_argument("--audio", type=Path, required=True)
    p.add_argument("--tier", type=int, default=1)
    p.add_argument("--tickets", type=int)
    args = parser.parse_args()
    try:
        if args.command == "import":
            import_audio(args)
            print(f"Imported {args.id}")
        else:
            print(f"Music catalogue {args.command}: {build(args.project, args.command == 'check')} tracks")
    except (ValueError, KeyError, OSError, subprocess.CalledProcessError) as exc:
        parser.exit(1, str(exc) + "\n")


if __name__ == "__main__":
    main()
