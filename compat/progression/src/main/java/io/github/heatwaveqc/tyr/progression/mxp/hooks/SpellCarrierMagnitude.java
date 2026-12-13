package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.foundation.SpellMagnitudeScope;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;

/** Server-side, write-once cast magnitude snapshot for explicitly supported
 * persistent native carriers. Never written by an item or inferred from owner.
 * A consumer must verify its own exact native carrier and damage boundary. */
public final class SpellCarrierMagnitude {
    private SpellCarrierMagnitude(){}
    private static final String KEY="tyr_progression:spell_magnitude";
    public static void bind(Entity carrier,float factor){
        if(carrier==null||carrier.level().isClientSide||factor==1||!SpellMagnitudeScope.valid(factor))return;
        var data=carrier.getPersistentData();
        if(!data.contains(KEY))data.putFloat(KEY,factor);
    }
    public static float factor(Entity carrier){
        if(carrier==null||carrier.level().isClientSide)return 1;
        var data=carrier.getPersistentData();
        if(!data.contains(KEY,Tag.TAG_FLOAT))return 1;
        float factor=data.getFloat(KEY);
        return SpellMagnitudeScope.valid(factor)?factor:1;
    }
}
