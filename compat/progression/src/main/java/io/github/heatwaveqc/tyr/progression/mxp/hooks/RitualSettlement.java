package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.mxp.MxpMod;
import io.github.heatwaveqc.tyr.progression.mxp.MxpService;
import io.github.heatwaveqc.tyr.progression.mxp.core.RitualRewards;
import net.minecraft.server.level.ServerPlayer;

/** Shared native-only success settlement. Does not start, tick, or modify any ritual. */
public final class RitualSettlement {
    private RitualSettlement(){}
    public static boolean settle(ServerPlayer player,RitualRewards.Receipt receipt){
        if(receipt==null||!MxpPlayerPolicy.eligible(player)||!player.getUUID().equals(receipt.actor())||!MxpMod.active())return false;
        var rule=receipt.rule();
        if(rule==null)return false;
        if(rule.band().repeat()==0&&MxpService.inspect(player).firstCompletions().contains("ritual:"+rule.family()))return false;
        try {
            var status=MxpService.ritual(player,rule.family(),receipt.transaction(),rule.band().first(),rule.band().repeat());
            MagicAffinityReceipts.publish(player,"tyr_progression:ritual",receipt.transaction(),status,NativeMagicIdentity.ritual(receipt.recipeId()));
            return status.accepted();
        } catch(RuntimeException e){
            MxpMod.LOGGER.error("MXP ritual settlement failed ({})",receipt.recipeId(),e);
            return false;
        }
    }
}
