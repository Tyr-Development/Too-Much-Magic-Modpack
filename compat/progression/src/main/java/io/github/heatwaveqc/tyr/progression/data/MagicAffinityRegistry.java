package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Read-only server classification. Callers must prove native action identity and
 * terminal ownership before applying any future Path policy. */
public final class MagicAffinityRegistry extends SimpleJsonResourceReloadListener {
    private static volatile Map<MagicAffinityCatalog.Action,Set<String>> active=Map.of();
    public MagicAffinityRegistry(){super(new Gson(),"tyr_progression/magic_affinities");}
    @Override protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager manager,ProfilerFiller profiler){
        var files=new HashMap<String,JsonElement>();
        data.forEach((id,value)->files.put(id.toString(),value));
        active=MagicAffinityCatalog.read(files);
    }
    public static Set<String> tags(MagicAffinityCatalog.Action action){return MagicAffinityCatalog.tags(active,action);}
    public static Set<String> tagsFor(Iterable<MagicAffinityCatalog.Action> actions){return MagicAffinityCatalog.tagsFor(active,actions);}
    /** Origin must be a verified magical provider, never a payer or arbitrary item namespace. */
    public static Set<String> tagsForProvider(String provider,Iterable<MagicAffinityCatalog.Action> actions){
        return MagicAffinityCatalog.tagsForProvider(active,provider,actions);
    }
    public static boolean damageHas(DamageSource source,ResourceLocation affinity){
        return source!=null&&affinity!=null&&affinity.getPath().startsWith("magic/")&&
            source.is(TagKey.create(Registries.DAMAGE_TYPE,affinity));
    }
    public static void serverStopped(ServerStoppedEvent event){active=Map.of();}
}
