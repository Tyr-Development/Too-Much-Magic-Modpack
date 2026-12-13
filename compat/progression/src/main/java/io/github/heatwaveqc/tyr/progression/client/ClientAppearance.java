package io.github.heatwaveqc.tyr.progression.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

/** Expiring visual snapshots, scoped to the current client level. */
public final class ClientAppearance {
    private ClientAppearance(){}
    private static ClientLevel level;
    private record Snapshot(int flags,long tick){}
    private static final Map<UUID,Snapshot> ACTIVE=new HashMap<>();
    private static void reconcile(){
        ClientLevel current=Minecraft.getInstance().level;
        if(current!=level){ACTIVE.clear();level=current;}
        if(level!=null){
            long now=level.getGameTime();
            ACTIVE.values().removeIf(s->s.tick()>now||now-s.tick()>60);
        }
    }
    public static void accept(String uuid,String dimension,int flags){
        reconcile();
        if(level==null||!level.dimension().location().toString().equals(dimension)||flags<0||flags>3)return;
        try{
            UUID id=UUID.fromString(uuid);
            if(flags==0)ACTIVE.remove(id);
            else if(ACTIVE.size()<4096||ACTIVE.containsKey(id))ACTIVE.put(id,new Snapshot(flags,level.getGameTime()));
        }catch(IllegalArgumentException ignored){}
    }
    public static int flags(AbstractClientPlayer player){
        reconcile();
        if(player.level()!=level||!player.isAlive())return 0;
        var s=ACTIVE.get(player.getUUID());return s==null?0:s.flags();
    }
}
