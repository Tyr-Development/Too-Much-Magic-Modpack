package io.github.heatwaveqc.tmm.worldgen;

import java.util.List;
import java.util.Map;

public final class SafeSpawnPolicyTest {
    private static void expect(boolean value,String reason) {
        if(!value) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var defaults=SafeSpawnPolicy.parse(SafeSpawnPolicy.DEFAULT_EXCLUSIONS);
        expect(defaults.equals(SafeSpawnSearch.Settings.defaults().exclusions()),"default radii agree");
        expect(SafeSpawnPolicy.useOceanBand(defaults,true,true),"default ocean optimization");
        expect(!SafeSpawnPolicy.useOceanBand(defaults,false,true),"explicit full-height mode");
        expect(!SafeSpawnPolicy.useOceanBand(defaults,true,false),"incompatible generator full-height mode");
        expect(!SafeSpawnPolicy.useOceanBand(Map.of("minecraft:deep_dark",1500),true,true),"arbitrary biome full-height");
        expect(!SafeSpawnPolicy.useOceanBand(Map.of("minecraft:frozen_ocean",1500,"minecraft:deep_dark",1),true,true),"mixed policy full-height");
        expect(SafeSpawnPolicy.useOceanBand(Map.of("minecraft:frozen_ocean",1500,"minecraft:deep_dark",0),true,true),"disabled arbitrary ID ignored");
        expect(!SafeSpawnPolicy.useOceanBand(Map.of(),true,true),"empty policy disabled");
        expect(!SafeSpawnPolicy.useOceanBand(Map.of("minecraft:frozen_ocean",0),true,true),"zero policy disabled");
        expect(SafeSpawnPolicy.parse(List.of("example:foo/bar=10000","minecraft:frozen_ocean=0"))
            .equals(Map.of("example:foo/bar",10000,"minecraft:frozen_ocean",0)),"custom bounds");
        expect(!SafeSpawnPolicy.validEntry("minecraft:frozen_ocean=-1")
            && !SafeSpawnPolicy.validEntry("minecraft:frozen_ocean=10001")
            && !SafeSpawnPolicy.validEntry("frozen_ocean=1500")
            && !SafeSpawnPolicy.validEntry("minecraft:foo=bad")
            && !SafeSpawnPolicy.validEntry(1),"invalid entries");
        try {
            SafeSpawnPolicy.parse(List.of("minecraft:frozen_ocean=1500","minecraft:frozen_ocean=250"));
            throw new AssertionError("duplicate accepted");
        } catch(IllegalArgumentException expected) {}
        System.out.println("SafeSpawnPolicy: 12 regression checks passed");
    }
}
