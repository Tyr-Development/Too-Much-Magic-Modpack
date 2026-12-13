package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.ActivationSpec;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

/** Server-authorized timed/toggle gate over effects of ordinary owned skill nodes. */
public final class SkillActivation {
    private SkillActivation(){}
    private static final ThreadLocal<Boolean> REQUESTING=ThreadLocal.withInitial(()->false);
    private static String key(String path,String skill){
        return "tyr_progression:activation/"+UUID.nameUUIDFromBytes((path+"|"+skill).getBytes(StandardCharsets.UTF_8));
    }
    private static long now(ServerPlayer p){return p.server.overworld().getGameTime();}
    private static String groupKey(String path,String group){
        return "tyr_progression:activation_group/"+UUID.nameUUIDFromBytes((path+"|"+group).getBytes(StandardCharsets.UTF_8));
    }
    private static String member(String skill){
        return UUID.nameUUIDFromBytes(skill.getBytes(StandardCharsets.UTF_8)).toString();
    }
    private static ActivationSpec.State get(ServerPlayer p,String path,String skill){
        return get(p,path,skill,PathRegistry.activation(path,skill));
    }
    private static ActivationSpec.State get(ServerPlayer p,String path,String skill,ActivationSpec spec){
        if(spec!=null&&!spec.exclusiveGroup().isEmpty()){
            var selected=ProgressionApi.mode(p,groupKey(path,spec.exclusiveGroup()),"off");
            return selected.equals(member(skill))?new ActivationSpec.State(Long.MAX_VALUE,0):ActivationSpec.State.empty();
        }
        return ActivationSpec.State.decode(ProgressionApi.mode(p,key(path,skill),"0/0"));
    }
    private static boolean owned(ServerPlayer p,String path,String skill){return owned(p,path,skill,PathRegistry.snapshot());}
    private static boolean owned(ServerPlayer p,String path,String skill,PathRegistry.Snapshot snapshot){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p)
            &&snapshot.access().skillEligible(p,path,skill)&&ProgressionApi.track(p,path,snapshot).skillRank(skill)>0;
    }
    public static boolean active(ServerPlayer p,String path,String skill){return active(p,path,skill,PathRegistry.snapshot());}
    static boolean active(ServerPlayer p,String path,String skill,PathRegistry.Snapshot snapshot){
        var spec=snapshot.access().activation(path,skill);
        return spec!=null&&owned(p,path,skill,snapshot)&&get(p,path,skill,spec).active(now(p));
    }
    public static boolean canRequest(ServerPlayer p,String path,String skill){
        var spec=PathRegistry.activation(path,skill);
        if(spec==null||!owned(p,path,skill)||!io.github.heatwaveqc.tyr.progression.runtime.forms.NativeBloodCost.activationUseful(p,spec))return false;
        var before=get(p,path,skill);
        if(!before.active(now(p))&&!ActivationHooks.mayStart(p,path,skill))return false;
        var next=before.request(spec,now(p));
        return !next.equals(before)&&io.github.heatwaveqc.tyr.progression.runtime.forms.NativeBloodCost.activationAffordable(p,spec,()->before.active(now(p)));
    }
    public static long remaining(ServerPlayer p,String path,String skill){
        var state=get(p,path,skill);return Math.max(0,state.ready()-now(p));
    }
    public static boolean request(ServerPlayer p,String path,String skill){
        if(p.getServer()==null||!p.getServer().isSameThread()||REQUESTING.get()||!canRequest(p,path,skill))return false;
        REQUESTING.set(true);
        try{
            var spec=PathRegistry.activation(path,skill);
            var before=get(p,path,skill);long at=now(p);var next=before.request(spec,at);
            if(next.equals(before))return false;
            if(!spec.exclusiveGroup().isEmpty()){
                // Atomic single selection; switching to a different form implicitly disables the old one.
                var group=groupKey(path,spec.exclusiveGroup());
                return ProgressionApi.setMode(p,group,ActivationSpec.toggleSelection(
                    ProgressionApi.mode(p,group,"off"),member(skill)));
            }
            // Paid timed activation only. No spell credit here: the existing native
            // BloodPoolHandler receipt is the sole source of eligible MXP.
            if(!io.github.heatwaveqc.tyr.progression.runtime.forms.NativeBloodCost.payActivation(p,spec,before.active(at)))return false;
            if(!owned(p,path,skill))return false;
            if(!ProgressionApi.setMode(p,key(path,skill),next.encode()))return false;
            io.github.heatwaveqc.tyr.progression.runtime.forms.NativeBloodCost.afterActivation(p,spec,before.active(at));
            ActivationHooks.changed(p,path,skill);
            return true;
        }finally{REQUESTING.remove();}
    }
    /** Scoped operator recovery through the same state owner; does not activate or pay a skill. */
    public static String adminState(ServerPlayer p,String path,String skill){
        if(PathRegistry.activation(path,skill)==null)throw new IllegalArgumentException("Unknown activation");
        var spec=PathRegistry.activation(path,skill);
        if(!spec.exclusiveGroup().isEmpty())return get(p,path,skill).encode();
        return ProgressionApi.mode(p,key(path,skill),"0/0");
    }
    public static void adminReset(ServerPlayer p,String path,String skill,String expected){
        if(!adminState(p,path,skill).equals(expected))throw new IllegalStateException("Activation changed");
        var spec=PathRegistry.activation(path,skill);
        if(!spec.exclusiveGroup().isEmpty()){
            stop(p,path,skill);
            return;
        }
        if(!ProgressionApi.setMode(p,key(path,skill),ActivationSpec.State.empty().encode()))
            throw new IllegalStateException("Activation reset rejected");
    }
    public static void stopPath(ServerPlayer p,String path){
        var tree=PathRegistry.get(path);if(tree==null)return;
        for(var skill:tree.skills())if(PathRegistry.activation(path,skill.id())!=null)stop(p,path,skill.id());
    }
    static boolean hasEffect(String path,String skill,String type){
        var def=PathRegistry.get(path);
        return def!=null&&def.skills().stream().anyMatch(s->s.id().equals(skill)
            &&s.effects().stream().anyMatch(e->e.type().equals(type)));
    }
    static void stopEffect(ServerPlayer p,String type){
        for(var path:PathRegistry.all().values())for(var skill:path.skills())
            if(PathRegistry.activation(path.id(),skill.id())!=null
                &&skill.effects().stream().anyMatch(e->e.type().equals(type)))
                stop(p,path.id(),skill.id());
    }
    private static void stop(ServerPlayer p,String path,String skill){
        var before=get(p,path,skill);
        if(before.until()==0)return;
        var spec=PathRegistry.activation(path,skill);
        if(spec!=null&&!spec.exclusiveGroup().isEmpty())
            ProgressionApi.setMode(p,groupKey(path,spec.exclusiveGroup()),"off");
        else ProgressionApi.setMode(p,key(path,skill),before.stop().encode());
    }
    private static void reconcile(ServerPlayer p,boolean respawning){
        long at=now(p);
        for(var tree:PathRegistry.all().values())for(var skill:tree.skills()){
            var spec=PathRegistry.activation(tree.id(),skill.id());
            if(spec==null)continue;
            var state=get(p,tree.id(),skill.id());
            if(state.until()==0)continue;
            boolean sessionBound=ActivationHooks.sessionBound(skill);
            // Persistent selections remain stored while eligibility is temporarily
            // false. active() still checks owned() on every actual effect query.
            if(spec.shouldStop(state,at,owned(p,tree.id(),skill.id()),respawning,sessionBound))
                stop(p,tree.id(),skill.id());
        }
    }
    public static void reconcile(ServerPlayer p){reconcile(p,false);}
    public static void onRespawn(ServerPlayer p){reconcile(p,true);}
    /** Explicit destructive/admin cleanup remains distinct from lifecycle dormancy. */
    public static void stopAll(ServerPlayer p){for(var path:PathRegistry.all().keySet())stopPath(p,path);}
}
