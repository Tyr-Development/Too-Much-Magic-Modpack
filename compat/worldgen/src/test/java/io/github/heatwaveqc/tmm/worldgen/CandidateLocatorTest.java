package io.github.heatwaveqc.tmm.worldgen;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearch.*;

public final class CandidateLocatorTest {
    private static void expect(boolean yes, String message) {
        if (!yes) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        var zero = new Point(0,0);
        var s = new Settings(Map.of("minecraft:frozen_ocean",16),0,16,1000);
        var rejected = find(zero,42,s,(x,z)->{throw new AssertionError("dense scan after hit");},
            p->true,p->true,p->true);
        expect(rejected.status()==Status.NO_CANDIDATE && rejected.probes()==0,"locator hit rejects");
        var missed = find(zero,42,s,(x,z)->x==0&&z==0?16:0,
            p->true,p->true,p->false);
        expect(missed.status()==Status.NO_CANDIDATE,"locator miss does not certify");
        var clear = find(zero,42,s,(x,z)->0,p->true,p->true,p->false);
        expect(clear.status()==Status.FOUND && clear.probes()>0,"clear requires dense scan");
        var disabled = new Settings(Map.of("minecraft:frozen_ocean",0),0,16,1000);
        expect(find(zero,42,disabled,(x,z)->{throw new AssertionError();},p->true,p->true,
            p->{throw new AssertionError("disabled locator");}).status()==Status.FOUND,"disabled");
        var alternate = new Settings(Map.of("minecraft:frozen_ocean",8),32,16,1000);
        AtomicInteger calls = new AtomicInteger();
        var relocated = find(zero,42,alternate,(x,z)->0,p->true,p->true,
            p->{calls.incrementAndGet(); return p.equals(zero);});
        expect(relocated.status()==Status.FOUND && !relocated.position().orElseThrow().equals(zero)
            && calls.get()==2,"deterministic relocation after hit");
        System.out.println("CandidateLocator: 5 regression checks passed");
    }
}
