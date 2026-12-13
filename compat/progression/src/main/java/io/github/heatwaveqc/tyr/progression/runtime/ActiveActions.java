package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import java.util.Map;
import java.util.Set;

/** Trusted action catalog; command and packet delivery share the compiled route. */
public final class ActiveActions {
    private ActiveActions(){}
    public record Spec(String success,String unavailable){}
    private static final Map<String,Spec> ACTIONS=new java.util.LinkedHashMap<>();
    /** Composition-root registration owns both the action descriptor and its handler route. */
    static <C> void registerBuiltin(io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry<EffectHandlers.Handler> registry,
            String action,Spec spec,EffectHandlers.Capability<C> capability){
        java.util.Objects.requireNonNull(spec);
        if(ACTIONS.containsKey(action))throw new IllegalArgumentException("Duplicate active action "+action);
        registry.registerBuiltin(action,capability,route(action),
            io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        ACTIONS.put(action,spec);
    }
    private static void ensureRegistered(){EffectHandlers.registry();}
    public static Set<String> keys(){ensureRegistered();return Set.copyOf(ACTIONS.keySet());}
    public static boolean known(String action){ensureRegistered();return ACTIONS.containsKey(action);}
    public static Spec spec(String action){ensureRegistered();return ACTIONS.get(action);}
    static String route(String action){return "action:"+action;}
    public static boolean invoke(ServerPlayer p,String action){
        if(!known(action))return false;
        boolean[] result={false};
        EffectHandlers.dispatch(p,route(action),(handler,e,rank)->{if(!result[0])result[0]=handler.invoke(p,e,rank);});
        return result[0];
    }
}
