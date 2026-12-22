package io.github.heatwaveqc.tmm.worldgen;

import java.util.Map;
import static io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearch.*;

/** Standalone Java 21 regression suite, no game bootstrap. */
public final class SafeSpawnSearchTest {
    private static final Point ZERO = new Point(0,0);
    private static final String FROZEN = "minecraft:frozen_ocean";
    private static final String DEEP = "minecraft:deep_frozen_ocean";
    private static Settings settings(int radius, int range, long budget) {
        return new Settings(Map.of(FROZEN,radius,DEEP,radius),range,16,budget);
    }
    private static Result run(Settings s, TileOracle oracle) {
        return find(ZERO,42,s,oracle,p->true,p->true);
    }
    private static void expect(boolean yes, String message) {
        if (!yes) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        expect(Settings.defaults().exclusions().equals(Map.of(FROZEN,1500,DEEP,1500)), "defaults");
        expect(run(settings(1500,0,8000000),(x,z)->0).status()==Status.FOUND,"clear disk");
        // Tile 375 begins at block 1500. The whole tile is conservatively rejected.
        expect(run(settings(1500,0,8000000),(x,z)->x==375&&z==0?1500:0).status()==Status.NO_CANDIDATE,"inclusive positive boundary");
        expect(run(settings(1500,0,8000000),(x,z)->x==-375&&z==0?1500:0).status()==Status.NO_CANDIDATE,"negative boundary");
        expect(run(settings(1500,0,8000000),(x,z)->x==376&&z==0?1500:0).status()==Status.FOUND,"outside disk");
        expect(run(settings(1500,0,8000000),(x,z)->x==374&&z==1?1500:0).status()==Status.NO_CANDIDATE,"dense scan catches off-grid tile");
        expect(run(settings(1500,0,8000000),(x,z)->x==375&&z==375?1500:0).status()==Status.FOUND,"circle not square");
        expect(run(settings(1500,0,1),(x,z)->0).status()==Status.PROBE_BUDGET_EXHAUSTED,"budget fails closed");
        expect(run(settings(1500,0,8000000),(x,z)->-1).status()==Status.NO_CANDIDATE,"unknown fails closed");
        expect(run(settings(0,0,1),(x,z)->{throw new AssertionError("disabled probed");}).status()==Status.FOUND,"disabled");
        Settings small=settings(8,32,100000);
        Result a=run(small,(x,z)->x==0&&z==0?8:0);
        expect(a.status()==Status.FOUND&&!a.position().orElseThrow().equals(ZERO),"relocate");
        expect(a.equals(run(small,(x,z)->x==0&&z==0?8:0)),"deterministic");
        expect(find(ZERO,42,small,(x,z)->0,p->true,p->!p.equals(ZERO)).status()==Status.FOUND,"retry unsafe terrain");
        expect(find(ZERO,42,small,(x,z)->{throw new AssertionError("nonland probed");},p->false,p->true).status()==Status.NO_CANDIDATE,"skip nonland");
        expect(candidates(ZERO,42,small).stream().allMatch(p->p.x()*p.x()+p.z()*p.z()<=1024),"bounded candidate disk");
        try { settings(-1,0,1); throw new AssertionError("negative radius accepted"); } catch(IllegalArgumentException expected) {}
        System.out.println("SafeSpawnSearch: 15 regression checks passed");
    }
}
