package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityContext;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import java.util.Set;

/** Explicit source/form constraints are opt-in data; unknown context is never a bonus. */
public final class FormEffectSpec {
    private FormEffectSpec(){}
    private static final Set<String> MELEE=Set.of("dragon_form_melee","dragon_claw_weapon_melee","jawr_wolf_melee");
    private static final Set<String> BITES=Set.of("jawr_bite","jawr_wolf_bite","jawr_vampire_bite");
    private static final Set<String> BREATH_DAMAGE=Set.of("dragonsurvival:fire_breath","dragonsurvival:forest_breath","dragonsurvival:lightning_breath");
    public static boolean breathDamage(String id){return BREATH_DAMAGE.contains(id);}
    /** Compatibility API; candidate compilation uses its own immutable registration metadata. */
    public static void validate(Definition.Effect fx){
        if(!fx.params().containsKey("native_attack")&&!fx.params().containsKey("native_mining"))return;
        validate(fx,EffectHandlers.registry().context(fx.type()));
    }
    public static void validate(Definition.Effect fx,CapabilityContext context){
        String attack=fx.params().get("native_attack"), mining=fx.params().get("native_mining");
        if(attack!=null){
            boolean melee=MELEE.contains(attack),bite=BITES.contains(attack),breath=attack.equals("dragon_breath");
            if(context.attack()==CapabilityContext.NativeAttack.NONE||!(melee||bite||breath))
                throw new IllegalArgumentException("Unknown/unsupported native attack context");
            if(!fx.weapon().isEmpty()&&!fx.weapon().equals("*"))throw new IllegalArgumentException("Native attack cannot target an ordinary weapon");
            if(melee){
                if(!fx.damageTag().isEmpty()&&!fx.damageTag().equals("minecraft:player_attack"))
                    throw new IllegalArgumentException("Form melee uses direct native player_attack only");
            }else{
                // JAWR native hurt calls supply vanilla player_attack, not a Witchery damage ID.
                if(bite&&!fx.damageTag().equals("minecraft:player_attack"))
                    throw new IllegalArgumentException("Native bite requires scoped player_attack");
                if(breath&&!breathDamage(fx.damageTag()))
                    throw new IllegalArgumentException("Native breath requires verified direct breath damage ID");
                if(context.attack()!=CapabilityContext.NativeAttack.SOURCE_AWARE)
                    throw new IllegalArgumentException("Native bite/breath must use a source-aware effect");
                if(fx.params().containsKey("delivery")&&!fx.params().get("delivery").equals("any"))
                    throw new IllegalArgumentException("Native bite/breath requires delivery any");
            }
        }
        if(mining!=null&&(!context.nativeMining()||!Set.of("dragon_claw","jawr_wolf_claw").contains(mining)))
            throw new IllegalArgumentException("Native mining is legal speed only");
    }
}
