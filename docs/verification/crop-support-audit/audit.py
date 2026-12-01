#!/usr/bin/env python3
"""Read-only inventory comparison, not a Minecraft runtime test.

Run from any directory: python3 audit.py /path/to/26.3/client.jar
The JSON goes to stdout. No Gradle dependencies or game worlds are needed.
"""
import hashlib
import json
from pathlib import Path
import re
import sys
import zipfile

root = Path(__file__).resolve().parents[3]
source_path = root / "mods/ic2/src/main/java/ic2/core/crop/Ic2Crops.java"
source = source_path.read_text()
seed_body = source.split("public static void registerBaseSeeds() {", 1)[1].split(
    "\n  @Override", 1
)[0]
seeds = {}
for namespace, name, count, card in re.findall(
    r"registerBaseSeed\(\s*new ItemStack\((Items|Blocks|Ic2Items)\.([A-Z_]+)"
    r"(?:,\s*(\d+))?\),\s*(\w+)", seed_body
):
    owner = "ic2" if namespace == "Ic2Items" else "minecraft"
    seeds[f"{owner}:{name.lower()}"] = {"card": card, "stack_count": int(count or 1)}
explicit_registrations = len(seeds)
enum_path = source_path.with_name("Ic2CropType.java")
garden = re.search(r"EnumSet\.range\(Ic2CropType\.(\w+), Ic2CropType\.(\w+)\)", seed_body)
loop_registrations = 0
if garden and "registerBaseSeed(new ItemStack(item), Ic2CropType.getCropCard(type)" in seed_body:
    loop_registrations = 1
    entries = re.findall(r'^  (\w+)\("([a-z0-9_]+)",', enum_path.read_text(), re.MULTILINE)
    names = [name for name, _ in entries]
    for name, item in entries[names.index(garden[1]):names.index(garden[2]) + 1]:
        key = f"minecraft:{item}"
        if key in seeds:
            raise ValueError(f"Duplicate garden seed {item}")
        seeds[key] = {"card": name, "stack_count": 1}
if seed_body.count("registerBaseSeed(") != explicit_registrations + loop_registrations:
    raise SystemExit("Registration syntax changed or duplicate items exist; review parser first.")

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

jar = Path(sys.argv[1])
with zipfile.ZipFile(jar) as archive:
    version = json.loads(archive.read("version.json"))
    if version["id"] != "26.3":
        raise SystemExit("This audit targets the release 26.3 inventory.")
    tags = {
        kind: json.loads(archive.read(f"data/minecraft/tags/item/{kind}.json"))["values"]
        for kind in ["saplings", "small_flowers", "flowers"]
    }
    crop_blocks = json.loads(archive.read("data/minecraft/tags/block/crops.json"))["values"]
    item_files = set(archive.namelist())
    candidate_names = """
        bamboo sweet_berries glow_berries crimson_fungus warped_fungus
        shelf_mushroom red_shrub bush firefly_bush open_eyeblossom closed_eyeblossom
        golden_dandelion sunflower lilac peony rose_bush pink_petals wildflowers
        cactus_flower chorus_flower vine weeping_vines twisting_vines
        small_dripleaf big_dripleaf spore_blossom kelp seagrass sea_pickle
        moss_block pale_moss_block pale_hanging_moss hanging_roots crimson_roots
        warped_roots nether_sprouts short_grass tall_grass fern large_fern
        short_dry_grass tall_dry_grass dead_bush leaf_litter lily_pad glow_lichen moss_carpet pale_moss_carpet
    """.split()
    candidate_names += [family + suffix for family in ("tube", "brain", "bubble", "fire", "horn")
                        for suffix in ("_coral", "_coral_fan", "_coral_block")]
    candidates = []
    for name in candidate_names:
        if f"assets/minecraft/items/{name}.json" not in item_files:
            raise SystemExit(f"Candidate item missing from 26.3: {name}")
        key = f"minecraft:{name}"
        candidates.append({"item": key, "base_seed_registered": key in seeds})

alternate_seeds = {"minecraft:torchflower": "minecraft:torchflower_seeds"}
flower_rows = [
    {"item": key, "planting_item": alternate_seeds.get(key, key),
     "supported": alternate_seeds.get(key, key) in seeds}
    for key in tags["small_flowers"]
]
crop_inputs = {
    "beetroots": "beetroot_seeds", "carrots": "carrot", "potatoes": "potato",
    "wheat": "wheat_seeds", "melon_stem": "melon_seeds", "pumpkin_stem": "pumpkin_seeds",
    "torchflower_crop": "torchflower_seeds", "pitcher_crop": "pitcher_pod",
}
crop_rows = [
    {"block": key, "planting_item": f"minecraft:{crop_inputs[key.split(':')[1]]}",
     "supported": f"minecraft:{crop_inputs[key.split(':')[1]]}" in seeds}
    for key in crop_blocks
]
tf_tag = root / "mods/twilightforest/src/generated/resources/data/minecraft/tags/item/saplings.json"
tf_saplings = json.loads(tf_tag.read_text())["values"]
print(json.dumps({
    "scope": "Static source registration and locked-release resource inventory; no runtime test",
    "minecraft_version": version,
    "minecraft_client_sha256": sha(jar),
    "source_sha256": {str(source_path.relative_to(root)): sha(source_path),
                      str(enum_path.relative_to(root)): sha(enum_path),
                      str(tf_tag.relative_to(root)): sha(tf_tag)},
    "base_seeds": seeds,
    "vanilla_tags": tags,
    "vanilla_saplings_missing_base_seed": [key for key in tags["saplings"] if key not in seeds],
    "small_flowers": flower_rows,
    "farm_crops": crop_rows,
    "other_vanilla_candidates": candidates,
    "optional_mod_saplings_missing_base_seed": [key for key in tf_saplings if key not in seeds]
        + (["ic2:rubber_sapling"] if "ic2:rubber_sapling" not in seeds else []),
}, ensure_ascii=False, indent=2))
