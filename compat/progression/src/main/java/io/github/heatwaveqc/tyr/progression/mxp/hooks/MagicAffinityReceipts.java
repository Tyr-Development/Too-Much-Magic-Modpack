package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityRegistry;
import io.github.heatwaveqc.tyr.progression.mxp.MxpService;
import io.github.heatwaveqc.tyr.progression.mxp.MxpMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import java.util.Set;

/** Observational event after the existing authoritative settlement. Not a new award,
 * pre-cast discount, target-hit proof, or permission to modify native effects.
 * Accepted settlement owns deduplication; no extra UUID, ledger, or currency. */
public final class MagicAffinityReceipts {
    private MagicAffinityReceipts(){}
    public static final class Settled extends Event {
        private final ServerPlayer actor;
        private final String source,transaction;
        private final MagicActionIdentity identity;
        private final Set<String> affinities;
        private Settled(ServerPlayer actor,String source,String transaction,MagicActionIdentity identity,Set<String> affinities){
            this.actor=actor;this.source=source;this.transaction=transaction;this.identity=identity;this.affinities=Set.copyOf(affinities);
        }
        public ServerPlayer actor(){return actor;}
        public String source(){return source;}
        public String transaction(){return transaction;}
        public MagicActionIdentity identity(){return identity;}
        public Set<String> affinities(){return affinities;}
    }
    /** A separate observation stream: a verified native effect boundary, not an XP
     * settlement. One event per instrumented native effect, not per input or tick.
     * Consumers must not add Settled and Observed together as cast counts. */
    public static final class Observed extends Event {
        private final ServerPlayer actor;
        private final MagicActionIdentity identity;
        private final Set<String> affinities;
        private Observed(ServerPlayer actor,MagicActionIdentity identity,Set<String> affinities){
            this.actor=actor;this.identity=identity;this.affinities=Set.copyOf(affinities);
        }
        public ServerPlayer actor(){return actor;}
        public MagicActionIdentity identity(){return identity;}
        public Set<String> affinities(){return affinities;}
    }
    /** No MXP active/config/award gate; native adapter owns attribution and completion. */
    public static void observe(ServerPlayer p,MagicActionIdentity identity){
        if(identity==null||!identity.evidence().direct()||!MxpPlayerPolicy.eligible(p))return;
        try{
            var affinities=MagicAffinityRegistry.tagsForProvider(identity.provider(),identity.actions());
            if(!affinities.isEmpty())NeoForge.EVENT_BUS.post(new Observed(p,identity,affinities));
        }catch(RuntimeException|LinkageError failure){
            MxpMod.LOGGER.warn("Direct magic observation rejected ({}): {}",identity.provider(),failure.toString());
        }
    }
    public static MxpService.AwardStatus resource(ServerPlayer p,String source,String tx,double nominal,double pool,double actual,MagicActionIdentity identity){
        var status=MxpService.resource(p,source,tx,nominal,pool,actual);
        publish(p,source,tx,status,identity);
        return status;
    }
    public static void publish(ServerPlayer p,String source,String tx,MxpService.AwardStatus status,MagicActionIdentity identity){
        if(identity==null||identity.evidence().direct()||!status.accepted()||status.duplicate()||!MxpPlayerPolicy.eligible(p))return;
        try{
            var affinities=MagicAffinityRegistry.tagsForProvider(identity.provider(),identity.actions());
            if(!affinities.isEmpty())NeoForge.EVENT_BUS.post(new Settled(p,source,tx,identity,affinities));
        }catch(RuntimeException|LinkageError failure){
            MxpMod.LOGGER.warn("Magic affinity observation rejected ({}): {}",source,failure.toString());
        }
    }
}
