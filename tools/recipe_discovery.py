#!/usr/bin/env python3
"""Audit recipe-book coverage and generate missing material-based unlocks.

Existing advancements remain authoritative. Generated discovery advancements use
OR criteria: obtaining any item/tag ingredient reveals the recipe, not its output.
Machine processes, hidden recipes, and dynamic CustomRecipes are not book entries.
"""
import argparse
from collections import Counter
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MODS = ("infrastructure", "ic2", "twilightforest", "teacraft", "packaging", "firearms", "logistics", "music")
BOOK_TYPES = {
    "minecraft:crafting_shaped", "minecraft:crafting_shapeless",
    "minecraft:smelting", "minecraft:blasting", "minecraft:smoking",
    "minecraft:campfire_cooking", "minecraft:stonecutting",
    "minecraft:smithing_transform", "minecraft:smithing_trim",
    "minecraft:crafting_transmute", "minecraft:crafting_dye",
    "ic2:shaped", "ic2:shapeless", "twilightforest:no_template_smithing",
    "twilightforest:simple_repair", "twilightforest:complex_repair",
}


def resources(mod, kind):
    result = {}
    for source in ("main", "generated"):
        root = ROOT / "mods" / mod / "src" / source / "resources/data"
        for path in sorted(root.glob(f"*/{kind}/**/*.json")):
            ns, _, name = path.relative_to(root).as_posix().split("/", 2)
            key = f"{ns}:{name[:-5]}"
            if key in result:
                raise ValueError(f"Duplicate {kind} resource: {key}")
            result[key] = (path, json.loads(path.read_text(encoding="utf-8-sig")))
    return result


def ingredient_selectors(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, list):
        for entry in value:
            yield from ingredient_selectors(entry)
    elif isinstance(value, dict):
        if "item" in value:
            yield value["item"]
        elif "tag" in value:
            yield "#" + value["tag"]
        elif "fluid" in value:
            # Discovery needs a concrete inventory item; keep the recipe's
            # fluid-capability matching untouched (including universal cells).
            containers = {"minecraft:water": ("minecraft:water_bucket", "ic2:water_cell"),
                          "minecraft:lava": ("minecraft:lava_bucket", "ic2:lava_cell")}
            if value["fluid"] not in containers:
                raise ValueError(f"Review fluid discovery: {value}")
            yield from containers[value["fluid"]]
        else:
            raise ValueError(f"Unsupported ingredient: {value}")
    else:
        raise ValueError(f"Unsupported ingredient: {value}")


def discovery(recipe_id, recipe):
    inputs = list(recipe.get("key", {}).values()) + recipe.get("ingredients", [])
    inputs += [recipe[key] for key in ("ingredient", "base", "addition", "template") if key in recipe]
    selectors = sorted({s for value in inputs for s in ingredient_selectors(value)})
    if not selectors:
        raise ValueError(f"No inventory discovery ingredient: {recipe_id}")
    criteria = {
        f"has_ingredient_{i}": {
            "trigger": "minecraft:inventory_changed",
            "conditions": {"items": [{"items": s if s.startswith("#") else [s]}]},
        }
        for i, s in enumerate(selectors)
    }
    criteria["has_the_recipe"] = {
        "trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": [recipe_id]}
    }
    return {"parent": "minecraft:recipes/root", "criteria": criteria,
            "requirements": [list(criteria)], "rewards": {"recipes": [recipe_id]}}


def audit(write=False):
    report = {}
    errors = []
    for mod in MODS:
        recipes = resources(mod, "recipe")
        advancements = resources(mod, "advancement")
        existing = {}
        generated = {}
        for aid, (path, data) in advancements.items():
            if aid.split(":", 1)[1].startswith("recipes/discovery/"):
                generated[aid] = (path, data)
            else:
                for rid in data.get("rewards", {}).get("recipes", []):
                    existing.setdefault(rid, []).append(data)
        expected = {}
        excluded = Counter()
        covered = 0
        for rid, (_, recipe) in recipes.items():
            if recipe["type"] not in BOOK_TYPES or recipe.get("hidden", False):
                excluded[recipe["type"]] += 1
                continue
            covered += 1
            if rid in existing:
                if not any(any(c["trigger"] != "minecraft:recipe_unlocked"
                               for c in adv.get("criteria", {}).values()) for adv in existing[rid]):
                    errors.append(f"Only self-unlock criteria: {rid}")
                continue
            ns, name = rid.split(":", 1)
            aid = f"{ns}:recipes/discovery/{name}"
            expected[aid] = discovery(rid, recipe)
            path = ROOT / "mods" / mod / f"src/main/resources/data/{ns}/advancement/recipes/discovery/{name}.json"
            text = json.dumps(expected[aid], ensure_ascii=False, indent=2) + "\n"
            if write:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text)
            elif not path.exists() or path.read_text() != text:
                errors.append(f"Missing or stale discovery: {rid}")
        for aid in generated.keys() - expected.keys():
            errors.append(f"Obsolete generated discovery (review before deleting): {aid}")
        report[mod] = {"recipes": len(recipes), "book_recipes": covered,
                       "discovery_added": len(expected), "excluded_types": dict(sorted(excluded.items()))}
    if errors:
        raise ValueError("\n".join(errors))
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=("build", "check"))
    args = parser.parse_args()
    print(json.dumps(audit(args.mode == "build"), ensure_ascii=False, indent=2))
