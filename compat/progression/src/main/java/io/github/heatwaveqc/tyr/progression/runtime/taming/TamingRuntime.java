package io.github.heatwaveqc.tyr.progression.runtime.taming;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import io.github.heatwaveqc.tyr.progression.mixin.CompanionMobGoalsAccess;
import io.github.heatwaveqc.tyr.progression.mixin.CompanionPatrolAccess;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import io.github.heatwaveqc.tyr.progression.runtime.resources.PathResources;
import io.github.heatwaveqc.tyr.progression.state.ProgressionAttachments;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.ai.goal.Goal;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import io.github.heatwaveqc.tyr.progression.runtime.TargetedAbilities;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import java.util.*;

/** Entity-owned permanent companionship. No world scans, spawn/clone, teleport,
 * force-loaded chunks, companion cap, XP proxy or arbitrary target packet. */
public final class TamingRuntime {
    private TamingRuntime(){}
    private static final TagKey<EntityType<?>> EXCLUDED=TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("tyr_progression","boss_exempt"));
    private record Threat(UUID entity,ServerLevel level,long until){}
    // At most one recent threat per connected owner, not one entry per pet.
    private static final Map<UUID,Threat> THREATS=new HashMap<>();
    public static void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,TamingRuntime::interact);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,TamingRuntime::target);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST,TamingRuntime::guardDamage);
        NeoForge.EVENT_BUS.addListener(TamingRuntime::recordDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,TamingRuntime::companionKill);
        NeoForge.EVENT_BUS.addListener(TamingRuntime::join);
        NeoForge.EVENT_BUS.addListener(TamingRuntime::tick);
        NeoForge.EVENT_BUS.addListener(TamingRuntime::logout);
        NeoForge.EVENT_BUS.addListener(TamingRuntime::stopped);
    }
    public static boolean hasCompanionReceipt(Mob mob){
        return mob.hasData(ProgressionAttachments.COMPANION.get());
    }
    private static boolean supported(Mob mob){
        return TamePolicy.supported(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())
            &&mob instanceof Raider;
    }
    private static Optional<TamePolicy.State> state(Mob mob){
        return !supported(mob)||!hasCompanionReceipt(mob)?Optional.empty():
            TamePolicy.decode(mob.getData(ProgressionAttachments.COMPANION.get()),mob.getUUID());
    }
    private static boolean canAdopt(Mob mob){
        if(!supported(mob)||!mob.isAlive()||mob.hasCustomName()||mob.isPassenger()||mob.isVehicle()
            ||mob.getType().is(EXCLUDED)||hasCompanionReceipt(mob)
            ||mob instanceof OwnableEntity owned&&owned.getOwnerUUID()!=null)return false;
        Raider raider=(Raider)mob;
        return !raider.hasRaid()&&!raider.isCaptain()&&!raider.isPatrolLeader()
            &&!raider.hasPatrolTarget()&&!((CompanionPatrolAccess)raider).tyr$isPatrolling();
    }
    private static long now(ServerLevel level){return level.getServer().overworld().getGameTime();}
    private static ServerPlayer owner(Mob mob,TamePolicy.State s){
        if(!(mob.level() instanceof ServerLevel level))return null;
        var p=level.getServer().getPlayerList().getPlayer(s.owner());
        return p!=null&&p.level()==level&&p.isAlive()&&!p.isSpectator()?p:null;
    }
    private static UUID nativeOwner(LivingEntity e){
        if(e instanceof OwnableEntity owned)return owned.getOwnerUUID();
        return null;
    }
    private static boolean protectedTarget(LivingEntity e,ServerPlayer p){
        return !(e instanceof Mob)||!(e instanceof Enemy)||e.getType().is(EXCLUDED)||!e.isAlive()
            ||e==p||p.isAlliedTo(e)||nativeOwner(e)!=null
            ||e instanceof Mob m&&hasCompanionReceipt(m);
    }
    private static LivingEntity threat(Mob mob,TamePolicy.State s){
        if(s.waiting()||!(mob.level() instanceof ServerLevel level))return null;
        var p=owner(mob,s);var t=THREATS.get(s.owner());
        if(p==null||t==null||t.level()!=level||!TamePolicy.threatFresh(now(level),t.until())
            ||mob.distanceToSqr(p)>32*32)return null;
        var e=level.getEntity(t.entity());
        return e instanceof LivingEntity target&&!protectedTarget(target,p)&&mob.distanceToSqr(target)<=32*32?target:null;
    }
    private static boolean allowed(Mob mob,TamePolicy.State s,LivingEntity candidate){
        return candidate!=null&&candidate==threat(mob,s);
    }
    private static void install(Mob mob){
        var goals=((CompanionMobGoalsAccess)mob).tyr$companionGoals();
        if(goals.getAvailableGoals().stream().noneMatch(w->w.getGoal() instanceof CompanionGoal))
            goals.addGoal(1,new CompanionGoal(mob));
        mob.setPersistenceRequired();
        if(mob instanceof Raider raider){
            raider.setCanJoinRaid(false);
            ((CompanionPatrolAccess)raider).tyr$setPatrolling(false);
        }
    }
    private static void stop(Mob mob){
        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.setAggressive(false);
    }
    private static void interact(PlayerInteractEvent.EntityInteract event){
        if(event.isCanceled()||event.getHand()!=InteractionHand.MAIN_HAND
            ||!(event.getEntity() instanceof ServerPlayer p)||!TargetedAbilities.nativeTaming(p)
            ||TargetedAbilities.checkingPermission()||!(event.getTarget() instanceof Mob mob))return;
        if(attempt(p,mob,()->!event.isCanceled())){
            event.setCancellationResult(InteractionResult.SUCCESS);event.setCanceled(true);
        }
    }
    public static boolean attempt(ServerPlayer p,Mob mob,java.util.function.BooleanSupplier permission){
        if(!MxpPlayerPolicy.eligible(p)||!p.isAlive()||!p.getMainHandItem().isEmpty()
            ||mob.level()!=p.level()||!p.canInteractWithEntity(mob,0)||!p.hasLineOfSight(mob))return false;
        // Ownership commands remain available after Path departure; acquisition does not.
        if(hasCompanionReceipt(mob)){
            var s=state(mob).orElse(null);
            if(s==null||!s.belongsTo(p.getUUID())||!permission.getAsBoolean())return false;
            var next=s.toggle();
            mob.setData(ProgressionAttachments.COMPANION.get(),next.encode());
            stop(mob);
            p.displayClientMessage(Component.literal(next.waiting()?"Companion waiting.":"Companion following."),true);
            return true;
        }
        if(NewbieMode.isNewbie(p)||!canAdopt(mob))return false;
        var effects=EffectRuntime.active(p).stream().filter(a->a.effect().type().equals("tame"))
            .sorted(Comparator.comparing(EffectRuntime.Active::id)).toList();
        for(var a:effects){
            var fx=a.effect();var spec=TamePolicy.validate(fx);
            if(!Selectors.entity(fx.selector(),mob))continue;
            if(!permission.getAsBoolean())return false;
            if(spec.cost()>0&&!PathResources.spend(p,spec.resource(),spec.cost(),"tame/"+mob.getUUID()))continue;
            // Existing mob, existing UUID/equipment, no entity creation.
            var s=new TamePolicy.State(p.getUUID(),mob.getUUID(),false);
            mob.setData(ProgressionAttachments.COMPANION.get(),s.encode());
            if(mob.hasData(ProgressionAttachments.CHARM_UNTIL.get()))
                mob.removeData(ProgressionAttachments.CHARM_UNTIL.get());
            install(mob);stop(mob);
            ProgressionApi.recordExternal(p,"tyr_progression:tame_succeeded");
            p.displayClientMessage(Component.literal("Tamed "+mob.getDisplayName().getString()+". Use Taming again to wait/follow."),true);
            return true;
        }
        return false;
    }
    private static void join(EntityJoinLevelEvent event){
        if(!event.getLevel().isClientSide()&&event.getEntity() instanceof Mob mob
            &&state(mob).isPresent()){install(mob);stop(mob);}
    }
    private static void tick(EntityTickEvent.Pre event){
        if(!(event.getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel))return;
        var s=hasCompanionReceipt(mob)?state(mob).orElse(null):null;
        if(mob.tickCount%20==0&&(hasCompanionReceipt(mob)||NativeCompanionOwnership.candidate(mob)||
            hasBonusModifier(mob))){
            refreshBonuses(mob,bonusOwner(mob,s),s==null);
        }
        if(s==null)return; // Native pets keep their native AI; invalid receipts never grant ownership.
        if(mob instanceof Raider raider)raider.setCanJoinRaid(false);
        // Native goals still handle melee/crossbow attacks, but may only target
        // the recent actual hostile actor selected for the owner.
        LivingEntity wanted=threat(mob,s);
        if(mob.getTarget()!=wanted){
            mob.setTarget(wanted);
            if(wanted==null)mob.getNavigation().stop();
        }
        if(wanted==null&&mob.isAggressive())mob.setAggressive(false);
    }
    private static final TagKey<EntityType<?>> BOSSES=TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("tyr_progression","bosses"));
    private static final TagKey<EntityType<?>> MINIBOSSES=TagKey.create(Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("tyr_progression","minibosses"));
    private static ServerPlayer bonusOwner(Mob mob,TamePolicy.State s){
        if(!mob.isAlive()||mob.getType().is(EXCLUDED)||mob.getType().is(BOSSES)||mob.getType().is(MINIBOSSES))return null;
        if(hasCompanionReceipt(mob)){
            if(s==null)return null;
            UUID nativeId=NativeCompanionOwnership.ownerId(mob);
            return nativeId!=null&&!nativeId.equals(s.owner())?null:owner(mob,s);
        }
        return NativeCompanionOwnership.owner(mob);
    }
    private static boolean hasBonusModifier(Mob mob){
        for(var attr:List.of(Attributes.MAX_HEALTH,Attributes.ARMOR,Attributes.MOVEMENT_SPEED)){
            var instance=mob.getAttribute(attr);
            if(instance==null)continue;
            for(String key:List.of("health","armor","speed"))
                if(instance.getModifier(ResourceLocation.fromNamespaceAndPath("tyr_progression","companion/"+key))!=null)return true;
        }
        return false;
    }
    private static boolean matchingBonus(EffectRuntime.Active a,Mob mob,String type,boolean nativeOwned){
        var fx=a.effect();
        return fx.type().equals(type)&&Selectors.entity(fx.selector(),mob)&&
            io.github.heatwaveqc.tyr.progression.foundation.CompanionBonusPolicy.scope(
                fx.params().getOrDefault("ownership","progression"),nativeOwned);
    }
    private static boolean eligibleBonusOwner(ServerPlayer p){
        return p!=null&&MxpPlayerPolicy.eligible(p)&&!NewbieMode.isNewbie(p);
    }
    private static double bonus(ServerPlayer p,Mob mob,String type,double cap,boolean nativeOwned){
        if(!eligibleBonusOwner(p))return 0;
        return Math.min(cap,io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects.type(p,type).stream()
            .filter(a->matchingBonus(a,mob,type,nativeOwned))
            .mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum());
    }
    private static boolean sameCompanionOwner(Mob mob,ServerPlayer p){
        if(p.getUUID().equals(NativeCompanionOwnership.ownerId(mob)))return true;
        return hasCompanionReceipt(mob)&&state(mob).map(s->s.belongsTo(p.getUUID())).orElse(false);
    }
    private static void damageBonus(LivingIncomingDamageEvent event,Mob mob,ServerPlayer p,boolean nativeOwned){
        if(!eligibleBonusOwner(p)||event.isCanceled()||event.getAmount()<=0)return;
        var source=event.getSource();var target=event.getEntity();
        boolean melee=source.getDirectEntity()==mob&&
            (source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)||
             source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK_NO_AGGRO));
        boolean projectile=source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot&&shot.getOwner()==mob;
        if(nativeOwned&&(!melee&&!projectile||target instanceof net.minecraft.world.entity.player.Player||
            target==mob||p.isAlliedTo(target)||target instanceof Mob other&&sameCompanionOwner(other,p)))return;
        double hitRate=0,baseRate=0;
        for(var a:io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects.type(p,"companion_damage")){
            if(!matchingBonus(a,mob,"companion_damage",nativeOwned))continue;
            double rate=a.effect().amountPerRank()*a.rank();
            if("native_base".equals(a.effect().params().get("basis"))){
                if(melee||projectile)baseRate+=rate;
            }else hitRate+=rate;
        }
        if(hitRate<=0&&baseRate<=0)return;
        var attack=mob.getAttribute(Attributes.ATTACK_DAMAGE);
        double base=melee&&attack!=null?attack.getBaseValue():projectile?event.getAmount():0;
        event.setAmount((float)io.github.heatwaveqc.tyr.progression.foundation.CompanionBonusPolicy.damage(
            event.getAmount(),base,hitRate,baseRate));
    }
    private static void modifier(Mob mob,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,String key,double value,AttributeModifier.Operation op){
        var instance=mob.getAttribute(attr);if(instance==null)return;
        var id=ResourceLocation.fromNamespaceAndPath("tyr_progression","companion/"+key);
        var old=instance.getModifier(id);
        if(old!=null&&old.amount()==value&&old.operation()==op)return;
        if(old!=null)instance.removeModifier(id);
        if(value>0)instance.addTransientModifier(new AttributeModifier(id,value,op));
    }
    private static void refreshBonuses(Mob mob,ServerPlayer p,boolean nativeOwned){
        modifier(mob,Attributes.MAX_HEALTH,"health",bonus(p,mob,"companion_health",2,nativeOwned),AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(mob,Attributes.ARMOR,"armor",bonus(p,mob,"companion_armor",20,nativeOwned),AttributeModifier.Operation.ADD_VALUE);
        modifier(mob,Attributes.MOVEMENT_SPEED,"speed",bonus(p,mob,"companion_speed",1,nativeOwned),AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if(mob.getHealth()>mob.getMaxHealth())mob.setHealth(mob.getMaxHealth());
        double heal=bonus(p,mob,"companion_regeneration",20,nativeOwned);
        if(heal>0&&mob.isAlive()&&mob.getHealth()<mob.getMaxHealth())mob.heal((float)heal);
    }
    private static void companionKill(LivingDeathEvent event){
        if(event.isCanceled()||!(event.getSource().getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel))return;
        var s=state(mob).orElse(null);if(s==null)return;
        var p=owner(mob,s);var victim=event.getEntity();
        if(p==null||!MxpPlayerPolicy.eligible(p)||NewbieMode.isNewbie(p)||!(victim instanceof Mob)||!(victim instanceof Enemy)
            ||victim==mob||victim.getType().is(EXCLUDED)||p.isAlliedTo(victim)||nativeOwner(victim)!=null
            ||victim instanceof Mob m&&hasCompanionReceipt(m))return;
        ProgressionApi.recordExternal(p,"tyr_progression:companion_kill");
    }
    private static void target(LivingChangeTargetEvent event){
        if(!(event.getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel))return;
        var s=state(mob).orElse(null);
        if(s!=null&&event.getNewAboutToBeSetTarget()!=null&&!allowed(mob,s,event.getNewAboutToBeSetTarget()))
            event.setNewAboutToBeSetTarget(null);
        // Native owner pets must not acquire their own companion as a target.
        if(event.getNewAboutToBeSetTarget() instanceof Mob target){
            var t=state(target).orElse(null);
            if(t!=null&&t.belongsTo(nativeOwner(mob)))event.setNewAboutToBeSetTarget(null);
        }
    }
    private static void guardDamage(LivingIncomingDamageEvent event){
        if(event.getEntity().level().isClientSide())return;
        var source=event.getSource().getEntity();
        if(source instanceof Mob mob){
            var s=state(mob).orElse(null);
            if(s!=null){
                if(!allowed(mob,s,event.getEntity())){event.setCanceled(true);return;}
                damageBonus(event,mob,bonusOwner(mob,s),false);
            }else if(!hasCompanionReceipt(mob)&&NativeCompanionOwnership.candidate(mob)){
                damageBonus(event,mob,bonusOwner(mob,null),true);
            }
        }
        if(event.getEntity() instanceof Mob mob){
            var s=state(mob).orElse(null);
            if(s!=null&&(source instanceof ServerPlayer p&&s.belongsTo(p.getUUID())
                ||source instanceof LivingEntity e&&s.belongsTo(nativeOwner(e))))
                event.setCanceled(true);
        }
    }
    private static void recordDamage(LivingDamageEvent.Post event){
        if(!Float.isFinite(event.getNewDamage())||event.getNewDamage()<=0)return;
        if(event.getEntity() instanceof ServerPlayer p&&event.getSource().getEntity() instanceof LivingEntity enemy)
            record(p,enemy);
        else if(event.getSource().getEntity() instanceof ServerPlayer p)
            record(p,event.getEntity());
    }
    private static void record(ServerPlayer p,LivingEntity target){
        if(!MxpPlayerPolicy.eligible(p)||!(p.level() instanceof ServerLevel level)
            ||target.level()!=level||protectedTarget(target,p))return;
        long now=now(level);
        if(now>=0&&now<=Long.MAX_VALUE-TamePolicy.THREAT_TICKS)
            THREATS.put(p.getUUID(),new Threat(target.getUUID(),level,now+TamePolicy.THREAT_TICKS));
    }
    private static void logout(PlayerEvent.PlayerLoggedOutEvent event){THREATS.remove(event.getEntity().getUUID());}
    private static void stopped(ServerStoppedEvent event){THREATS.clear();}
    /** Idle/follow/wait navigation only. Yield MOVE/LOOK to native combat while a
     * verified threat is current. Float/emergency native goal priority 0 wins. */
    private static final class CompanionGoal extends Goal{
        private final Mob mob;
        CompanionGoal(Mob mob){this.mob=mob;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){var s=state(mob).orElse(null);return s!=null&&threat(mob,s)==null;}
        @Override public boolean canContinueToUse(){return canUse();}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void start(){mob.getNavigation().stop();}
        @Override public void stop(){mob.getNavigation().stop();}
        @Override public void tick(){
            var s=state(mob).orElse(null);if(s==null)return;
            var p=owner(mob,s);
            if(s.waiting()||p==null||mob.distanceToSqr(p)<=3*3||mob.distanceToSqr(p)>64*64){
                mob.getNavigation().stop();return;
            }
            if(mob.tickCount%10==0)mob.getNavigation().moveTo(p,1.0);
        }
    }
}
