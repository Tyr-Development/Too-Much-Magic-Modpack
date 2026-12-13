package io.github.heatwaveqc.tyr.progression.runtime.resources;

import io.github.heatwaveqc.tyr.progression.core.ExperienceEconomy;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.ResourceShieldPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects;
import io.github.heatwaveqc.tyr.progression.runtime.FeignDeath;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import io.github.heatwaveqc.tyr.progression.state.ProgressionAttachments;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** One non-stacking server-owned shield, configured by a Path effect. Selection
 * is frozen until reload/purchase; current mana only controls actual recharge. */
public final class ResourceShieldRuntime {
    private ResourceShieldRuntime(){}
    public static final String TYPE="rechargeable_resource_shield";
    private static final AtomicLong GENERATION=new AtomicLong();
    private static final Map<ServerPlayer,Cache> CACHE=new WeakHashMap<>();
    private static Map<String,Definition.Path> indexedDefinitions=Map.of();
    private static List<Definition.Path> shieldPaths=List.of();
    private static final TagKey<net.minecraft.world.damagesource.DamageType> BYPASS=
        TagKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("tyr_progression","resource_shield_bypass"));
    private record Owned(Definition.Path path,String effectId,double fraction,double rate,int delay,List<String> priority){}
    private record Cache(Map<String,Definition.Path> definitions,List<ExperienceEconomy.PaidRank> purchases,
                         long generation,String path,Optional<PersonalManaRegistry.Selected> selected){}
    private record State(double charge,double carry,long damage,long recharge){
        static State empty(){return new State(0,0,-1,-1);}
        String encode(){return Long.toUnsignedString(Double.doubleToRawLongBits(charge),36)+"/"+
            Long.toUnsignedString(Double.doubleToRawLongBits(carry),36)+"/"+
            Long.toString(damage,36)+"/"+Long.toString(recharge,36);}
        static State decode(String value){
            try{
                String[] s=value.split("/",-1);
                if(s.length!=4)return empty();
                double c=Double.longBitsToDouble(Long.parseUnsignedLong(s[0],36));
                double r=Double.longBitsToDouble(Long.parseUnsignedLong(s[1],36));
                long d=Long.parseLong(s[2],36),t=Long.parseLong(s[3],36);
                return Double.isFinite(c)&&c>=0&&Double.isFinite(r)&&r>=0&&d>=-1&&t>=-1
                    ?new State(c,r,d,t):empty();
            }catch(RuntimeException bad){return empty();}
        }
    }
    public record View(String provider,double charge,double maximum,boolean enabled,boolean available){}
    public static void register(){
        // These declare native capacity bindings, not a fixed eligible roster.
        // Exact-pinned adapters provide the actual authoritative read/debit.
        PersonalManaRegistry.declare("irons_spellbooks:mana",Set.of("attribute:irons_spellbooks:max_mana"));
        PersonalManaRegistry.declare("ars_nouveau:mana",Set.of("attribute:ars_nouveau:ars_nouveau.perk.max_mana","resource:ars_nouveau:personal_mana"));
        PersonalManaRegistry.declare("psi:personal",Set.of("attribute:psi:total_psi"));
        PersonalManaRegistry.declare("mahoutsukai:personal_mana",Set.of("resource:mahoutsukai:personal_mana"));
        PersonalManaRegistry.declare("rootsclassic:terra",Set.of("resource:rootsclassic:terra"));
        NativePersonalManaAdapters.register();
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ResourceShieldRuntime::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ResourceShieldRuntime::damage);
        NeoForge.EVENT_BUS.addListener(ResourceShieldRuntime::logout);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone event)->onClone(event));
        NeoForge.EVENT_BUS.addListener(ResourceShieldRuntime::stopped);
    }
    public static void invalidate(){GENERATION.incrementAndGet();}
    private static boolean eligible(ServerPlayer p){
        return MxpPlayerPolicy.eligible(p)&&p.isAlive()&&!NewbieMode.isNewbie(p)
            &&!(p instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }
    private static String key(String path){
        return "tyr_progression:shield/"+UUID.nameUUIDFromBytes(path.getBytes(StandardCharsets.UTF_8));
    }
    private static State state(ServerPlayer p,String path){return State.decode(ProgressionApi.mode(p,key(path),""));}
    private static void save(ServerPlayer p,String path,State s){ProgressionApi.setMode(p,key(path),s.encode());}
    public static void resetPath(ServerPlayer p,String path){
        if(!ProgressionApi.mode(p,key(path),"").isEmpty())save(p,path,State.empty());
        CACHE.remove(p);
    }
    private static List<Definition.Path> configuredShieldPaths(){
        var current=PathRegistry.all();
        if(indexedDefinitions!=current){
            indexedDefinitions=current;
            shieldPaths=current.values().stream().filter(path->path.skills().stream()
                .flatMap(s->s.effects().stream()).anyMatch(f->TYPE.equals(f.type()))).toList();
        }
        return shieldPaths;
    }
    /** Inspect owned definitions even while a toggle is off, so a purchase or
     * reload selects the pool without requiring a subsequent activation. */
    private static Optional<Owned> owned(ServerPlayer p){
        Owned best=null;
        for(var path:configuredShieldPaths()){
            var track=ProgressionApi.track(p,path.id());
            if(!track.joined())continue;
            for(var skill:path.skills())for(int n=0;n<skill.effects().size();n++){
                var configured=skill.effects().get(n);
                if(!TYPE.equals(configured.type()))continue;
                int rank=io.github.heatwaveqc.tyr.progression.core.ProgressionMath.effectRank(path,track,skill,configured);
                if(rank<1)continue;
                var effect=configured.atRank(rank);
                double f=Math.min(1,effect.amountPerRank()*rank);
                if(!Double.isFinite(f)||f<=0)continue;
                String id=path.id().replace(':','/')+"/"+skill.id().replace(':','/')+"/"+n;
                var priority=List.of(effect.params().getOrDefault("payer_priority",
                    "irons_spellbooks:mana,mahoutsukai:personal_mana,psi:personal").split(","));
                var candidate=new Owned(path,id,f,
                    MechanicalSpec.number(effect.params(),"recharge_fraction",.05,.000001,1),
                    MechanicalSpec.integer(effect.params(),"after_damage_ticks",100,0,72000),priority);
                if(best==null||f>best.fraction()||f==best.fraction()&&id.compareTo(best.effectId())<0)
                    best=candidate;
            }
        }
        return Optional.ofNullable(best);
    }
    private static boolean enabled(ServerPlayer p,Owned o){
        return eligible(p)&&!FeignDeath.active(p)&&ActiveEffects.type(p,TYPE).stream()
            .anyMatch(a->a.id().equals(o.effectId())&&TYPE.equals(a.effect().type()));
    }
    private static boolean fresh(ServerPlayer p,Owned o,Cache c){
        return c!=null&&c.definitions()==PathRegistry.all()&&c.generation()==GENERATION.get()
            &&c.path().equals(o.path().id())&&c.purchases().equals(p.getData(ProgressionAttachments.LEDGER.get()).economy().paidRanks());
    }
    private static long now(ServerPlayer p){return p.server.overworld().getGameTime();}
    private static Optional<PersonalManaRegistry.Selected> payer(ServerPlayer p,Owned o,boolean recalculate){
        var c=CACHE.get(p);
        if(!fresh(p,o,c)){
            if(!recalculate)return Optional.empty();
            var selected=PersonalManaRegistry.select(p,PersonalManaRegistry.discover(o.path()),o.priority());
            c=new Cache(PathRegistry.all(),p.getData(ProgressionAttachments.LEDGER.get()).economy().paidRanks(),
                GENERATION.get(),o.path().id(),selected);
            CACHE.put(p,c);
            var previous=state(p,o.path().id());
            save(p,o.path().id(),new State(previous.charge(),0,previous.damage(),previous.recharge()));
        }else if(recalculate&&c.selected().isEmpty()){
            // A provider may finish native initialization after login. This is
            // not a fallback: selection remains empty until every binding is known.
            var selected=PersonalManaRegistry.select(p,PersonalManaRegistry.discover(o.path()),o.priority());
            if(selected.isPresent()){
                c=new Cache(c.definitions(),c.purchases(),c.generation(),c.path(),selected);
                CACHE.put(p,c);
            }
        }
        return c.selected();
    }
    private static double capacity(Owned o,PersonalManaRegistry.Selected selected,PersonalManaRegistry.Snapshot current){
        // Gear removal cannot leave an oversized reserve. Increased effective
        // max is considered on the next authorized selection boundary.
        return Math.min(ResourceShieldPolicy.capacity(selected.pool(),o.fraction()),
            ResourceShieldPolicy.normalized(current.maximum(),current.reference())*o.fraction());
    }
    private static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.tickCount%10!=0||!eligible(p))return;
        var owned=owned(p);
        if(owned.isEmpty()){CACHE.remove(p);return;}
        var o=owned.get();var selected=payer(p,o,true);
        if(selected.isEmpty())return;
        var current=PersonalManaRegistry.current(p,selected.get());
        if(current.isEmpty())return;
        double cap=capacity(o,selected.get(),current.get());
        var old=state(p,o.path().id());long now=now(p);
        double charge=ResourceShieldPolicy.clamp(old.charge(),cap);
        if(!enabled(p,o)||charge>=cap){
            save(p,o.path().id(),new State(charge,0,old.damage(),old.recharge()));return;
        }
        if(!ResourceShieldPolicy.rechargeDue(now,old.damage(),old.recharge(),o.delay(),20)){
            save(p,o.path().id(),new State(charge,old.carry(),old.damage(),old.recharge()));return;
        }
        var s=current.get();
        var request=ResourceShieldPolicy.request(charge,cap,o.rate(),s.current(),s.reference(),s.quantum(),old.carry());
        // Stamp even failed attempts: no retry burst or double-debit same tick.
        save(p,o.path().id(),new State(charge,request.carry(),old.damage(),now));
        if(request.nativeAmount()<=0)return;
        var payment=PersonalManaRegistry.pay(p,selected.get(),request.nativeAmount());
        if(payment.isPresent()){
            var paid=payment.get().settlement();
            save(p,o.path().id(),new State(ResourceShieldPolicy.clamp(charge+paid.shieldCredit(),cap),
                request.carry(),old.damage(),now));
        }
    }
    private static void damage(LivingDamageEvent.Pre e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!eligible(p)||!Float.isFinite(e.getNewDamage())||e.getNewDamage()<=0)return;
        var found=owned(p);if(found.isEmpty())return;
        var o=found.get();var old=state(p,o.path().id());long now=now(p);
        save(p,o.path().id(),new State(old.charge(),0,now,old.recharge()));
        if(!enabled(p,o)||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            ||e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)||e.getSource().is(DamageTypes.GENERIC_KILL)
            ||e.getSource().is(BYPASS))return;
        var selected=payer(p,o,false);if(selected.isEmpty())return;
        var current=PersonalManaRegistry.current(p,selected.get());if(current.isEmpty())return;
        double cap=capacity(o,selected.get(),current.get());
        var hit=ResourceShieldPolicy.damage(old.charge(),cap,e.getNewDamage());
        save(p,o.path().id(),new State(hit.charge(),0,now,old.recharge()));
        e.setNewDamage((float)hit.remaining());
    }
    /** Server-only projection for future menu/HUD synchronization. */
    public static View view(ServerPlayer p){
        var o=owned(p);if(o.isEmpty())return new View("",0,0,false,false);
        var owner=o.get();var selected=payer(p,owner,false);
        if(selected.isEmpty())return new View("",0,0,enabled(p,owner),false);
        var current=PersonalManaRegistry.current(p,selected.get());
        if(current.isEmpty())return new View("",0,0,enabled(p,owner),false);
        double cap=capacity(owner,selected.get(),current.get());
        return new View(current.get().priorityProvider(),ResourceShieldPolicy.clamp(state(p,owner.path().id()).charge(),cap),
            cap,enabled(p,owner),true);
    }
    private static void onClone(PlayerEvent.Clone e){
        if(e.isWasDeath()&&e.getEntity() instanceof ServerPlayer p){
            for(var path:PathRegistry.all().values())
                if(path.skills().stream().flatMap(s->s.effects().stream()).anyMatch(f->TYPE.equals(f.type())))resetPath(p,path.id());
        }
    }
    private static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)CACHE.remove(p);
    }
    private static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent e){
        CACHE.clear();indexedDefinitions=Map.of();shieldPaths=List.of();
    }
}
