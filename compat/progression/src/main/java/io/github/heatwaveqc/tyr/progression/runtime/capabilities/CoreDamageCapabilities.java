package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.CoreDamagePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class CoreDamageCapabilities {
    private CoreDamageCapabilities(){}
    public abstract static class Ranked<C> implements EffectHandlers.Capability<C>{
        @Override public final boolean supportsRankValues(){return true;}
    }
    public static final class Melee extends Ranked<CoreDamagePolicy.Melee>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_MELEE;}
        public CoreDamagePolicy.Melee decode(Definition.Effect e){return CoreDamagePolicy.Melee.decode(e);}
        public EffectHandlers.Handler bind(CoreDamagePolicy.Melee c){return new MeleeBound(c);}
    }
    private record MeleeBound(CoreDamagePolicy.Melee config) implements EffectHandlers.Handler{
        @Override public double meleeBonus(ServerPlayer p,LivingIncomingDamageEvent e,Definition.Effect fx,int rank){return CoreDamageNative.melee(p,e,fx,rank,config);}
    }
    public static final class SourceDamage extends Ranked<CoreDamagePolicy.SourceDamage>{
        @Override public CapabilityContext context(){return CapabilityContext.FORM_SOURCE_AWARE;}
        public CoreDamagePolicy.SourceDamage decode(Definition.Effect e){return CoreDamagePolicy.SourceDamage.decode(e);}
        public EffectHandlers.Handler bind(CoreDamagePolicy.SourceDamage c){return new SourceBound(c);}
    }
    private record SourceBound(CoreDamagePolicy.SourceDamage config) implements EffectHandlers.Handler{
        @Override public double sourceDamageBonus(ServerPlayer p,LivingIncomingDamageEvent e,Definition.Effect fx,ItemStack weapon,boolean melee,boolean arrow,int rank){
            return CoreDamageNative.source(p,e,fx,weapon,melee,arrow,rank,config);
        }
    }
    public static final class Resistance extends Ranked<CoreDamagePolicy.Resistance>{
        public CoreDamagePolicy.Resistance decode(Definition.Effect e){return CoreDamagePolicy.Resistance.decode(e);}
        public EffectHandlers.Handler bind(CoreDamagePolicy.Resistance c){return new ResistanceBound(c);}
    }
    private record ResistanceBound(CoreDamagePolicy.Resistance config) implements EffectHandlers.Handler{
        @Override public double resistanceFactor(LivingIncomingDamageEvent e,int rank){return CoreDamageNative.resistance(e,rank,config);}
    }
    public static final class Evasion implements EffectHandlers.Capability<CoreDamagePolicy.Evasion>{
        public CoreDamagePolicy.Evasion decode(Definition.Effect e){return CoreDamagePolicy.Evasion.decode(e);}
        public EffectHandlers.Handler bind(CoreDamagePolicy.Evasion c){return new EvasionBound(c);}
    }
    private record EvasionBound(CoreDamagePolicy.Evasion config) implements EffectHandlers.Handler{
        @Override public double dodgeChance(ServerPlayer p,LivingIncomingDamageEvent e,boolean direct,int rank){return CoreDamageNative.evasion(e,rank,config);}
    }
    public static final class Direct implements EffectHandlers.Capability<CoreDamagePolicy.Direct>{
        @Override public CapabilityContext context(){return CapabilityContext.AUTOMATIC;}
        public CoreDamagePolicy.Direct decode(Definition.Effect e){return CoreDamagePolicy.Direct.decode(e);}
        public EffectHandlers.Handler bind(CoreDamagePolicy.Direct c){return new DirectBound(c);}
    }
    private record DirectBound(CoreDamagePolicy.Direct config) implements EffectHandlers.Handler{
        @Override public double dodgeChance(ServerPlayer p,LivingIncomingDamageEvent e,boolean direct,int rank){return config.chance(rank,direct);}
    }
}
