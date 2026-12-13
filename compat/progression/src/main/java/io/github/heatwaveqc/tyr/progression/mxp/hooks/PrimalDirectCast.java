package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/** Both native personal cast callsites, no payment or item-consumption dependency. */
public final class PrimalDirectCast {
    private PrimalDirectCast(){}
    private static boolean eligible(Level level,LivingEntity caster){
        return caster instanceof ServerPlayer p&&level==p.level()&&MxpPlayerPolicy.eligible(p);
    }
    public static MagicActionIdentity capture(Object spellPackage,Level level,LivingEntity caster){
        try{
            if(!eligible(level,caster)||!ModList.get().getModContainerById("primalmagick")
                .map(m->m.getModInfo().getVersion().toString().equals("6.0.7")).orElse(false))return null;
            return NativeMagicIdentity.primalDirect(spellPackage);
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void completed(Level level,LivingEntity caster,MagicActionIdentity identity){
        if(identity!=null&&caster instanceof ServerPlayer p&&eligible(level,p))
            MagicAffinityReceipts.observe(p,identity);
    }
    public static void scroll(Object spellPackage,Level level,LivingEntity caster,Runnable original){
        var identity=capture(spellPackage,level,caster);
        original.run(); // native exceptions propagate; no false observation
        completed(level,caster,identity);
    }
}
