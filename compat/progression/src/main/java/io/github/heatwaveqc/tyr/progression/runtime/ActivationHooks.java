package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.ActivationLifecycle;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import net.minecraft.server.level.ServerPlayer;

/** Native lifecycle composition; trusted owners register during mod initialization. */
public final class ActivationHooks {
    private ActivationHooks(){}
    private static final ActivationLifecycle<ServerPlayer> HOOKS=new ActivationLifecycle<>();
    public static void register(String effect,ActivationLifecycle.Hooks<ServerPlayer> hooks){HOOKS.register(effect,hooks);}
    private static Definition.Skill skill(String path,String skill){
        var definition=PathRegistry.get(path);return definition==null?null:definition.skill(skill);
    }
    static boolean mayStart(ServerPlayer p,String path,String skill){return HOOKS.mayStart(p,skill(path,skill));}
    static boolean sessionBound(Definition.Skill skill){return HOOKS.sessionBound(skill);}
    static void changed(ServerPlayer p,String path,String skill){HOOKS.changed(p,skill(path,skill));}
}
