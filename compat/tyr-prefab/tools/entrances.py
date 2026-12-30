"""C04 thresholds in local donor coordinates. Replace explicit air only."""
from native_geometry import construction_bounds, relative_position

# (lowest X, feet Y, lowest Z, width, outward normal[, usable gate lanes]).
# Leave open courts, decks, ritual footprints and donor doors intact.
ENTRANCES = {
    "arcane_forge": ("dark_oak", [(32, 1, 20, 3, "north")]),  # Clibano annex
    "arcane_sanctum": ("birch", [(41, 1, 11, 3, "west")]),
    "celestial_observatory": ("birch", [
        (31, 7, 36, 3, "north"), (31, 7, 54, 3, "south"),
        (23, 7, 44, 3, "west"), (41, 7, 44, 3, "east"),
    ]),
    # The east wall meets an internal partition beside the central lane.
    "dark_citadel": ("dark_oak", [(22, 13, 12, 7, "north"), (48, 13, 24, 5, "east", 1)]),
    "dwarven_foundry": ("spruce", [(20, 4, 1, 9, "north")]),
    "elven_garden": ("oak", [(7, 1, 12, 3, "south"), (12, 1, 21, 3, "east")]),
    "mages_academy": ("dark_oak", [
        (14, 2, 3, 5, "north"), (14, 2, 25, 5, "south"), (30, 2, 13, 5, "east"),
    ]),
    "sanguine_temple": ("mangrove", [
        (43, 13, 11, 5, "north"), (43, 13, 45, 5, "south"),
        (28, 13, 26, 5, "west"), (62, 13, 26, 5, "east"),
        (42, 13, 58, 3, "east"), (48, 13, 58, 3, "west"),
    ]),
    "spirit_shrine": ("spruce", [
        (7, 1, 11, 3, "north"), (13, 1, 18, 3, "east"),
        (41, 1, 10, 3, "north"), (35, 1, 18, 3, "west"),
        # Both outdoor stair landings can be reached from the garden.
        (15, 2, 18, 3, "west"), (33, 2, 18, 3, "east"),
        (22, 2, 10, 5, "north"), (22, 2, 28, 5, "south"),
    ]),
    "witchs_manor": ("spruce", [(19, 7, 23, 2, "south")]),  # cellar stair, no door support
}


def threshold(wood, x, y, z, width, facing, lanes=3):
    """Emit (local point, block, properties) in an existing aperture."""
    along_x = facing in ("north", "south")
    closed = dict(facing=facing, open="false", powered="false")
    for i in range(width):
        a, b = (x+i, z) if along_x else (x, z+i)
        if width == 3:
            # An upper slab leaves 2.5 blocks of clearance at the Shrine stairs.
            yield (a, y+2, b), wood+"_slab", dict(type="top", waterlogged="false")
            for j, half in enumerate(("lower", "upper")):
                if i == 1:
                    yield (a, y+j, b), wood+"_door", dict(closed, half=half, hinge="left")
                else:
                    yield (a, y+j, b), wood+"_planks", {}
        elif abs(2*i - (width-1)) < lanes:
            # Keep up to three operable lanes centered in the rail.
            yield (a, y, b), wood+"_fence_gate", dict(closed, in_wall="false")
        else:
            yield (a, y, b), wood+"_fence", dict(
                north=str(not along_x).lower(), south=str(not along_x).lower(),
                west=str(along_x).lower(), east=str(along_x).lower(), waterlogged="false")


def fit_entrances(asset, house, *, undo=False):
    """Apply or verify and strip just the declared additions before frozen parity."""
    if house not in ENTRANCES:
        return 0
    wood, openings = ENTRANCES[house]
    changes = {}
    for opening in openings:
        for pos, name, properties in threshold(wood, *opening):
            if pos in changes:
                raise ValueError(f"{house}: overlapping entrances at {pos}")
            changes[pos] = name, [dict(name=k, value=v) for k, v in sorted(properties.items())]

    edits = []
    clear = asset["clearSpace"]
    face = clear["shape"]["direction"]
    low, _ = construction_bounds(clear, origin=(0, 0, 0))
    anchor = tuple(-v for v in low)
    for block in asset["blocks"]:
        pos = relative_position(block["startingPosition"], anchor, face, face)
        if pos not in changes:
            continue
        addition = changes.pop(pos)
        air = ("air", [])
        before, after = (addition, air) if undo else (air, addition)
        if block["blockDomain"] != "minecraft" or (block["blockName"], block["properties"]) != before:
            raise ValueError(f"{house}: unexpected entrance state at {pos}")
        edits.append((block, after))
    if changes:
        raise ValueError(f"{house}: missing authored entrance cells {sorted(changes)}")
    for block, after in edits:
        block["blockName"], block["properties"] = after
    return len(edits)
