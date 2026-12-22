"""Add starter items to authored containers, in local structure coordinates."""
import json

import nbtlib as nbt


def stock(root, kits):
    by_pos = {tuple(kit["at"]): kit for kit in kits}
    if len(by_pos) != len(kits):
        raise ValueError("Repeated starter container")
    for block in root["blocks"]:
        pos = tuple(map(int, block["pos"]))
        kit = by_pos.pop(pos, None)
        if kit is None:
            continue
        kind = "minecraft:barrel" if "barrel" in kit else "minecraft:chest"
        if root["palette"][block["state"]]["Name"] != kind:
            raise ValueError(f"Expected {kind} at {pos}")
        if "barrel" in kit:
            # Only plain barrels with no authored data may become supply barrels.
            if "nbt" in block:
                raise ValueError(f"Occupied barrel at {pos}")
            block["nbt"] = nbt.Compound({
                "id": nbt.String(kind),
                "CustomName": nbt.String(json.dumps({"text": kit["barrel"]})),
                "Items": nbt.List[nbt.Compound](),
            })
        tile = block["nbt"]
        if tile["id"] != kind or "LootTable" in tile:
            raise ValueError(f"Unexpected container data at {pos}")
        items = tile["Items"]
        slots = {int(stack["Slot"]) for stack in items}
        free = [i for i in range(27) if i not in slots]
        if len(kit["items"]) > len(free):
            raise ValueError(f"Starter kit does not fit at {pos}")
        for slot, (item, count) in zip(free, kit["items"].items()):
            if not 1 <= count <= 64:
                raise ValueError(f"Invalid count for {item}")
            items.append(nbt.Compound({
                "Slot": nbt.Byte(slot), "id": nbt.String(item), "count": nbt.Int(count)
            }))
    if by_pos:
        raise ValueError(f"Missing starter containers at {list(by_pos)}")
