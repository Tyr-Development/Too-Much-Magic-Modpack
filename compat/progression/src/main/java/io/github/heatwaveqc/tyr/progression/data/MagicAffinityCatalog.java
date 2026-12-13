package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Exact typed native/canonical action IDs, independently many-to-many.
 * Membership is classification only: no authority to charge, award, damage or heal. */
public final class MagicAffinityCatalog {
    private MagicAffinityCatalog(){}
    private static final Set<String> KINDS=Set.of("school","spell","glyph","focus","ritual","ability","effect","program_action","payload_source","spirit_aspect","provider");
    private static boolean validId(String id){return id!=null&&id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");}
    public record Action(String kind,String id){
        public Action {
            if(!KINDS.contains(kind)||!validId(id)||("provider".equals(kind)&&!id.endsWith(":magic")))throw new IllegalArgumentException("Invalid magic action "+kind+" "+id);
        }
    }
    public static Map<Action,Set<String>> read(Map<String,JsonElement> files){
        var result=new HashMap<Action,Set<String>>();
        for(var entry:files.entrySet()){
            String tag=entry.getKey();
            if(!validId(tag)||!tag.substring(tag.indexOf(':')+1).startsWith("magic/"))
                throw new IllegalArgumentException("Invalid magic affinity tag "+tag);
            var json=entry.getValue().getAsJsonObject();
            if(!json.has("schema")||json.get("schema").getAsInt()!=1||!json.has("values")||!json.get("values").isJsonArray())
                throw new IllegalArgumentException("Invalid magic affinity schema "+tag);
            var seen=new HashSet<Action>();
            for(var value:json.getAsJsonArray("values")){
                var row=value.getAsJsonObject();
                var action=new Action(row.get("kind").getAsString(),row.get("id").getAsString());
                if(!seen.add(action))throw new IllegalArgumentException("Duplicate magic affinity member "+tag+" "+action);
                result.computeIfAbsent(action,ignored->new HashSet<>()).add(tag);
            }
        }
        result.replaceAll((action,affinities)->Set.copyOf(affinities));
        return Map.copyOf(result);
    }
    /** Union of verified native categories and exact action IDs, not payment resources. */
    public static Set<String> tagsFor(Map<Action,Set<String>> catalog,Iterable<Action> actions){
        var result=new HashSet<String>();
        for(var action:actions)result.addAll(tags(catalog,action));
        return Set.copyOf(result);
    }
    /** Provider-wide default is explicit, not inferred from namespace, item or payer.
     * Call only at a verified magical action boundary with the originating provider. */
    public static Set<String> tagsForProvider(Map<Action,Set<String>> catalog,String provider,Iterable<Action> actions){
        var result=new HashSet<>(tagsFor(catalog,actions));
        if(provider!=null)result.addAll(tags(catalog,new Action("provider",provider+":magic")));
        return Set.copyOf(result);
    }
    public static Set<String> tags(Map<Action,Set<String>> catalog,Action action){
        return catalog.getOrDefault(action,Set.of());
    }
}
