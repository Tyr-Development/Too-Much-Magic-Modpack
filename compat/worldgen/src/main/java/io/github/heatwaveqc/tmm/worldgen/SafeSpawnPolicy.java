package io.github.heatwaveqc.tmm.worldgen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shared configuration policy, independent of Minecraft classes. */
public final class SafeSpawnPolicy {
    private SafeSpawnPolicy() {}
    public static final Set<String> SURFACE_OCEANS = Set.of(
        "minecraft:frozen_ocean", "minecraft:deep_frozen_ocean");
    public static final List<String> DEFAULT_EXCLUSIONS = List.of(
        "minecraft:frozen_ocean=1500", "minecraft:deep_frozen_ocean=1500");

    public static boolean validEntry(Object value) {
        if (!(value instanceof String text)) return false;
        int split=text.lastIndexOf('=');
        if(split<1 || !text.substring(0,split).matches("[a-z0-9_.-]+:[a-z0-9_./-]+")
            || !text.substring(split+1).matches("[0-9]{1,5}")) return false;
        return Integer.parseInt(text.substring(split+1))<=10000;
    }

    public static Map<String,Integer> parse(List<? extends String> entries) {
        Map<String,Integer> result=new LinkedHashMap<>();
        for(String entry:entries) {
            if(!validEntry(entry)) throw new IllegalArgumentException("Invalid exclusion: "+entry);
            int split=entry.lastIndexOf('=');
            String id=entry.substring(0,split);
            if(result.putIfAbsent(id,Integer.parseInt(entry.substring(split+1)))!=null)
                throw new IllegalArgumentException("Duplicate exclusion: "+id);
        }
        return Map.copyOf(result);
    }

    /** Restrict optimized mode to the two explicitly validated target IDs. */
    public static boolean useOceanBand(Map<String,Integer> exclusions, boolean enabled,
                                       boolean compatibleGenerator) {
        return enabled && compatibleGenerator
            && exclusions.entrySet().stream().anyMatch(e->e.getValue()>0)
            && exclusions.entrySet().stream().allMatch(e->e.getValue()==0
                || SURFACE_OCEANS.contains(e.getKey()));
    }
}
