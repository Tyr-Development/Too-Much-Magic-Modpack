"""Prefab 1.0.9 integer geometry, cross-checked by NativeBoundsOracle.java.

No world loading. Offsets use native's inverted axes (west-east, north-south).
The oracle executes the pinned PositionOffset and Minecraft Direction/BlockPos;
this model supplies a cheap fail-closed guard for every future conversion.
"""
FACING = ("north", "east", "south", "west")
VECTORS = {"north": (0,-1), "east": (1,0), "south": (0,1), "west": (-1,0)}


def relative_position(offset, origin, authored, facing):
    x = offset.get("westOffset",0)-offset.get("eastOffset",0)
    z = offset.get("northOffset",0)-offset.get("southOffset",0)
    for _ in range((FACING.index(facing)-FACING.index(authored)) % 4):
        x,z = -z,x
    return origin[0]+x, origin[1]+offset.get("heightOffset",0), origin[2]+z


def construction_bounds(clear, origin=(0,64,0), facing=None):
    shape = clear["shape"]
    facing = facing or shape["direction"]
    a = relative_position(clear["startingPosition"],origin,shape["direction"],facing)
    fx,fz = VECTORS[facing]
    # Native Structure.BuildStructure: counterClockWise(width-1), opposite(length-1), above(height).
    b = (a[0]+fz*(shape["width"]-1)-fx*(shape["length"]-1),
         a[1]+shape["height"],
         a[2]-fx*(shape["width"]-1)-fz*(shape["length"]-1))
    return tuple(map(min,zip(a,b))), tuple(map(max,zip(a,b)))


def authored_positions(native):
    def block_positions(block,kind):
        yield kind,block["startingPosition"]
        if block.get("subBlock") is not None:
            yield from block_positions(block["subBlock"],"sub-block")
    for block in native["blocks"]:
        yield from block_positions(block,"block")
    for tile in native["tileEntities"]:
        yield "block-entity",tile["startingPosition"]


def validate_construction_bounds(native):
    clear = native["clearSpace"]
    authored = clear["shape"]["direction"]
    positions = list(authored_positions(native))
    for facing in FACING:
        low,high = construction_bounds(clear,facing=facing)
        for kind,offset in positions:
            p = relative_position(offset,(0,64,0),authored,facing)
            if any(v<lo or v>hi for v,lo,hi in zip(p,low,high,strict=True)):
                raise ValueError(f"{native.get('name','house')}: {kind} {p} outside native {facing} bounds {low}..{high}")
