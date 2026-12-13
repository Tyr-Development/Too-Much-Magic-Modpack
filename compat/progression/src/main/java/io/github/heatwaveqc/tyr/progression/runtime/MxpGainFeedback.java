package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ExperienceEconomy;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.model.XpChannel;
import io.github.heatwaveqc.tyr.progression.network.MxpGainNetwork;
import io.github.heatwaveqc.tyr.progression.state.Ledger;
import io.github.heatwaveqc.tyr.progression.state.ProgressionAttachments;
import java.math.BigDecimal;
import io.github.heatwaveqc.tyr.progression.foundation.MxpFeedbackMath;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Coalesce real awards after publication; never infer gains from login or wallet polling. */
public final class MxpGainFeedback {
    private MxpGainFeedback(){}
    private record Pending(BigDecimal delta,BigDecimal lastXp){}
    private static final Map<UUID,Pending> pending=new HashMap<>();
    public static void register(){
        NeoForge.EVENT_BUS.addListener(MxpGainFeedback::tick);
        NeoForge.EVENT_BUS.addListener(MxpGainFeedback::logout);
        NeoForge.EVENT_BUS.addListener(MxpGainFeedback::respawn);
        NeoForge.EVENT_BUS.addListener(MxpGainFeedback::dimension);
        NeoForge.EVENT_BUS.addListener(MxpGainFeedback::stopped);
    }
    public static BigDecimal xp(Ledger ledger){return ledger.economy().currentXp().getOrDefault(XpChannel.MXP,BigDecimal.ZERO);}
    public static void committed(ServerPlayer player,Ledger before,Ledger after){
        var old=xp(before);var next=xp(after);var delta=MxpFeedbackMath.positiveDelta(old,next);
        if(delta.signum()<=0)return;
        var previous=pending.get(player.getUUID());
        if(previous!=null&&previous.lastXp().compareTo(old)==0)delta=delta.add(previous.delta());
        pending.put(player.getUUID(),new Pending(delta,next));
    }
    private static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.tickCount%5!=0)return;
        var award=pending.remove(p.getUUID());if(award==null||!p.isAlive()||p.isSpectator()||p.isCreative()||NewbieMode.isNewbie(p))return;
        var spec=PathRegistry.economyCatalog().systems().get(XpChannel.MXP);if(spec==null)return;
        var ledger=p.getData(ProgressionAttachments.LEDGER.get());
        if(xp(ledger).compareTo(award.lastXp())!=0)return;
        long level=ExperienceEconomy.level(ledger.economy(),spec);
        double fraction=MxpFeedbackMath.fraction(xp(ledger),spec.xpPerPoint(),level>=spec.maxLevel());
        String amount=award.delta().stripTrailingZeros().toPlainString();
        if(amount.length()>64)amount=award.delta().round(java.math.MathContext.DECIMAL64).toEngineeringString();
        MxpGainNetwork.send(p,new MxpGainNetwork.Gain(level,fraction,amount));
    }
    private static void logout(PlayerEvent.PlayerLoggedOutEvent e){pending.remove(e.getEntity().getUUID());}
    private static void respawn(PlayerEvent.PlayerRespawnEvent e){pending.remove(e.getEntity().getUUID());}
    private static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){pending.remove(e.getEntity().getUUID());}
    private static void stopped(ServerStoppedEvent e){pending.clear();}
}
