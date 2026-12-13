package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.ModeRegistry;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;

/** One registered mode contract for commands, packets and operator repair. */
public final class ModeRuntime {
    private ModeRuntime(){}
    private static final ModeRegistry<ServerPlayer> REGISTRY=new ModeRegistry<>(new ModeRegistry.Store<>(){
        public String read(ServerPlayer p,String key,String fallback){return ProgressionApi.mode(p,key,fallback);}
        public boolean write(ServerPlayer p,String key,String value){return ProgressionApi.setMode(p,key,value);}
        public boolean unlocked(ServerPlayer p,String effect){return EffectRuntime.hasActive(p,effect);}
        public boolean serverThread(ServerPlayer p){return p.getServer()!=null&&p.getServer().isSameThread();}
    });
    static {BuiltinModes.registerAll(REGISTRY);}
    public static Set<String> keys(){return REGISTRY.keys();}
    public static ModeRegistry.Spec spec(String action){return REGISTRY.spec(action);}
    public static String value(ServerPlayer p,String action){return REGISTRY.value(p,action);}
    public static boolean unlocked(ServerPlayer p,String action){return REGISTRY.unlocked(p,action);}
    public static boolean toggle(ServerPlayer p,String action){return REGISTRY.toggle(p,action);}
    public static void adminSet(ServerPlayer p,String action,String expected,String desired){REGISTRY.adminSet(p,action,expected,desired);}
    public static void forget(ServerPlayer p){REGISTRY.forget(p);}
}
