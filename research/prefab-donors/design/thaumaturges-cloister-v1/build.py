"""Original north-facing Thaumaturge's Cloister. Local grade 0, gate at X18."""
from pathlib import Path

import nbtlib as nbt

SIZE = (37, 13, 29)
grid = {}


def put(x, y, z, block, **props):
    name = block if ":" in block else "minecraft:" + block
    grid[x, y, z] = name, tuple(sorted(props.items()))


def pillar(x, z, top=5):
    for y in range(1, top + 1):
        put(x, y, z, "chiseled_stone_bricks" if y in (1, top) else "stone_bricks")


def pendant(x, z, ceiling, bottom=3):
    for y in range(bottom + 1, ceiling):
        put(x, y, z, "chain", axis="y", waterlogged="false")
    put(x, bottom, z, "lantern", hanging="true", waterlogged="false")


def gable(cx, start, end, radius, base):
    """Stepped slate roof with deep eaves and a glazed gable at either end."""
    for dx in range(-radius, radius + 1):
        y = base + radius - abs(dx)
        for z in range(start, end + 1):
            if not dx:
                put(cx, y, z, "polished_deepslate")
            else:
                put(cx + dx, y, z, "deepslate_tile_stairs",
                    facing="east" if dx < 0 else "west", half="bottom",
                    shape="straight", waterlogged="false")
        for z in (start + 1, end - 1):
            for h in range(base, y):
                glass = abs(dx) + h - base <= 2 and h > base
                put(cx + dx, h, z, "purple_stained_glass" if glass else "stripped_spruce_wood")


def grounds():
    # Reserve the full footprint, including air above the future infusion court.
    for x in range(SIZE[0]):
        for z in range(SIZE[2]):
            for y in range(1, SIZE[1]):
                put(x, y, z, "air")
            put(x, 0, z, "stone_bricks")
            if 2 <= x <= 8 and 4 <= z <= 23:
                put(x, 0, z, "spruce_planks")
            if 28 <= x <= 34 and 4 <= z <= 23:
                put(x, 0, z, "smooth_stone")
            if x in (0, 36) or z in (0, 28):
                put(x, 0, z, "polished_deepslate")
            if 11 <= x <= 25 and 6 <= z <= 20:
                # Two inset rings mark the altar axis without supplying a structure.
                a, b = abs(x - 18), abs(z - 13)
                ring = max(a, b)
                stone = "polished_andesite" if ring in (2, 6) else "smooth_stone"
                if a + b in (0, 5) or (a == b == 6):
                    put(x, 0, z, "purple_glazed_terracotta", facing="north" if x < 18 else "south")
                else:
                    put(x, 0, z, stone)
    for x in (2, 3, 7, 8, 28, 29, 33, 34):
        for z in (1, 2, 26, 27):
            put(x, 0, z, "rooted_dirt")
            put(x, 1, z, "azalea" if (x + z) % 3 else "flowering_azalea")


def wing(cx):
    for x in range(cx - 4, cx + 5):
        for z in range(3, 25):
            put(x, 5, z, "spruce_planks" if cx == 5 else "stone_bricks")
            if abs(x - cx) != 4 and z not in (3, 24):
                continue
            post = abs(x - cx) == 4 and z in (3, 8, 11, 15, 19, 24)
            if post:
                pillar(x, z)
                continue
            for y in range(1, 5):
                block = "stone_bricks" if y in (1, 4) else "white_terracotta"
                if y in (2, 3) and (z in (5, 6, 9, 17, 21, 22) or
                                    (z in (3, 24) and abs(x - cx) in (1, 2))):
                    block = "purple_stained_glass"
                if x in (9, 27) and (z in (12, 13, 14, 21, 22)):
                    if y <= 2 and z in (13, 21):
                        put(x, y, z, "spruce_door", facing="west" if cx == 5 else "east",
                            half="lower" if y == 1 else "upper", hinge="left",
                            open="false", powered="false")
                        continue
                    if y in (2, 3):
                        block = "purple_stained_glass"
                put(x, y, z, block)
    gable(cx, 2, 25, 5, 6)
    for z in (6, 12, 17, 22):
        pendant(cx, z, 5)
        put(cx, 6, z, "lantern", hanging="false", waterlogged="false")


def arcade():
    # Covered north entrance and rear gallery with a clear central sightline.
    for z0 in (2, 21):
        for x in range(10, 27):
            for z in range(z0, z0 + 4):
                put(x, 5, z, "spruce_planks")
                put(x, 6, z, "deepslate_tiles")
            for z in (z0, z0 + 3):
                if x in (10, 14, 16, 20, 22, 26):
                    pillar(x, z)
                elif x != 18:
                    put(x, 4, z, "stone_brick_stairs", half="top",
                        facing="west" if x in (11, 15, 17, 21, 23) else "east",
                        shape="straight", waterlogged="false")
        for x in (12, 18, 24):
            pendant(x, z0 + 1, 5)
    for x in range(15, 22):
        for z in range(1, 6):
            put(x, 6, z, "stripped_spruce_wood")
    gable(18, 0, 5, 3, 7)
    put(18, 7, 3, "lantern", hanging="false", waterlogged="false")
    for x in (16, 20):
        pillar(x, 1, 6)
    for x in (15, 21):
        for z in (1, 5):
            put(x, 5, z, "stone_bricks")
    for x in (10, 26):
        for z in (7, 11, 15, 19):
            put(x, 1, z, "chiseled_stone_bricks")
            put(x, 2, z, "lantern", hanging="false", waterlogged="false")


def furnishings():
    # Freestanding research pair. The shelf and workbench must be converted in play.
    for x in (4, 5):
        put(x, 1, 8, "thaumaturge:table_wood")
    put(2, 1, 6, "bookshelf")
    put(2, 1, 10, "crafting_table")
    put(34, 1, 17, "crafting_table")
    for x, z in ((2, 8), (2, 12), (34, 12)):
        put(x, 1, z, "barrel", facing="east" if x == 2 else "west", open="false")
    for z, part in ((21, "foot"), (22, "head")):
        put(3, 1, z, "purple_bed", facing="south", occupied="false", part=part)
    # Separate the sleeping alcove from the study with a low screen.
    for x in (2, 3, 4, 5):
        for y in (1, 2):
            put(x, y, 18, "spruce_planks")
    put(7, 1, 22, "chest", facing="north", type="single", waterlogged="false")
    for z in (5, 6, 7, 19, 20, 21):
        put(34, 1, z, "polished_andesite")
    put(34, 1, 8, "water_cauldron", level="3")
    put(34, 1, 19, "furnace", facing="west", lit="false")
    put(31, 1, 9, "stone_bricks")
    put(31, 2, 9, "cauldron")


def build():
    grounds()
    wing(5)
    wing(31)
    arcade()
    furnishings()
    palette = nbt.List[nbt.Compound]()
    blocks = nbt.List[nbt.Compound]()
    indexes = {}
    for pos, state in sorted(grid.items(), key=lambda pair: (pair[0][1], pair[0][2], pair[0][0])):
        if state not in indexes:
            indexes[state] = len(palette)
            name, props = state
            entry = nbt.Compound({"Name": nbt.String(name)})
            if props:
                entry["Properties"] = nbt.Compound({k: nbt.String(v) for k, v in props})
            palette.append(entry)
        blocks.append(nbt.Compound({"state": nbt.Int(indexes[state]), "pos": nbt.List[nbt.Int](pos)}))
    output = Path(__file__).parent / "prefab-extension" / "thaumaturges_cloister.nbt"
    output.parent.mkdir(exist_ok=True)
    nbt.File({"DataVersion": nbt.Int(3955), "size": nbt.List[nbt.Int](SIZE),
              "palette": palette, "blocks": blocks, "entities": nbt.List[nbt.Compound]()}).save(output, gzipped=True)


if __name__ == "__main__":
    build()
