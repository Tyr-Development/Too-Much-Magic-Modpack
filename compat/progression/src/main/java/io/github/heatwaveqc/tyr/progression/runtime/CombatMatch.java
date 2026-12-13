package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;

/** Shared existing offensive source/target/native-form/weapon boundary. */
public final class CombatMatch {
    private CombatMatch(){}
    public static boolean match(ServerPlayer p,LivingEntity target,DamageSource source,Definition.Effect fx){
        if(target==p||target instanceof Player||p.isAlliedTo(target)||
            (target instanceof TamableAnimal tame&&tame.isTame())||!Selectors.entity(fx.selector(),target)||!Selectors.damageSource(fx.damageTag(),source))return false;
        if(!io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext.attack(p,target,source,fx))return false;
        boolean melee=source.getDirectEntity()==p,projectile=source.getDirectEntity() instanceof Projectile;
        String delivery=fx.params().getOrDefault("delivery","any");
        if(delivery.equals("melee")&&!melee||delivery.equals("projectile")&&!projectile)return false;
        ItemStack weapon=melee?p.getMainHandItem():source.getDirectEntity() instanceof AbstractArrow arrow?arrow.getWeaponItem():ItemStack.EMPTY;
        return fx.weapon().isEmpty()||weapon!=null&&Selectors.item(fx.weapon(),weapon);
    }

}
