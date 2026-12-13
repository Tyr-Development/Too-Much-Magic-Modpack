package io.github.heatwaveqc.tyr.progression.runtime.taming;

import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.neoforged.fml.ModList;

/** Native provider-owned identity only; never infer ownership from proximity, trust or a leash. */
public final class NativeCompanionOwnership {
    private NativeCompanionOwnership(){}
    private static final String FEY="com.saphienyako.feywild.entity.base.intereface.IOwnable";
    private static final String GOETY="com.Polarice3.Goety.api.entities.IOwned";
    private static String namespace(Mob mob){return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace();}
    private static boolean pinned(String mod,String version){
        return ModList.get().getModContainerById(mod).filter(c->c.getModInfo().getVersion().toString().equals(version)
            ||c.getModInfo().getVersion().toString().startsWith(version+"+")).isPresent();
    }
    static boolean candidate(Mob mob){
        String ns=namespace(mob);
        return mob instanceof OwnableEntity||ns.equals("feywild")||ns.equals("goety");
    }
    static UUID ownerId(Mob mob){
        if(!candidate(mob))return null;
        UUID id=mob instanceof OwnableEntity owned?owned.getOwnerUUID():null;
        if(mob instanceof TamableAnimal tame&&!tame.isTame())return null;
        String ns=namespace(mob);
        try{
            UUID nativeId=null;
            if(ns.equals("feywild")){
                if(!pinned("feywild","5.6.4")&&!pinned("feywild","1.21.1-5.6.4"))return null;
                var api=Class.forName(FEY);
                if(!api.isInstance(mob))return null;
                Object owner=api.getMethod("getOwner").invoke(mob);
                if(!(owner instanceof UUID uuid))return null;
                nativeId=uuid;
            }else if(ns.equals("goety")){
                if(!pinned("goety","3.2.2"))return null;
                var api=Class.forName(GOETY);
                if(!api.isInstance(mob))return null;
                Object owner=api.getMethod("getTrueOwner").invoke(mob);
                Object uuid=api.getMethod("getOwnerId").invoke(mob);
                if(!(owner instanceof ServerPlayer p)||!p.getUUID().equals(uuid)||
                    !Boolean.FALSE.equals(mob.getClass().getMethod("isHostile").invoke(mob)))return null;
                nativeId=p.getUUID();
            }
            return id!=null&&nativeId!=null&&!id.equals(nativeId)?null:nativeId!=null?nativeId:id;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){return null;}
    }
    static ServerPlayer owner(Mob mob){
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel level)||!level.getServer().isSameThread())return null;
        UUID id=ownerId(mob);
        if(id==null)return null;
        ServerPlayer p=level.getServer().getPlayerList().getPlayer(id);
        return p!=null&&p.level()==level&&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&
            !(p instanceof net.neoforged.neoforge.common.util.FakePlayer)?p:null;
    }
}
